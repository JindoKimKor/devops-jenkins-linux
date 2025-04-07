import groovy.json.JsonSlurper

VERSION_SEPERATOR = '.'
VERSION_CONFIG_FILE_NAME = 'versions.json'

def pipeline

/**
 * A helper method for accessing the pipeline object from within the groovy script, should
 * allow us to call Jenkins Utility methods such as findFile, writeJson etc.
 *
 * @param pipeline       The pipeline object
 */
void pipelineHelper(def pipeline) {
    this.pipeline = pipeline
}

/**
 * A helper method for logging messages. If the script is running in a Jenkins pipeline,
 * it will use the 'echo' step; otherwise, it falls back to println.
 *
 * @param String message        The message to log/print
 */
void logMessage(String message) {
    try {
        // If running in Jenkins and 'echo' is available, use it
        echo message
    } catch (MissingMethodException e) {
        // Otherwise, fallback to standard output
        //groovylint-disable-next-line Println
        println message
    }
}

/**
 * Identifies subdirectories within a project folder that contain a `package.json` file.
 * This function is typically used to find directories that require testing or dependency installation.
 *
 * @param String projectFolder The path to the root project folder to scan for subdirectories.
 * @return String A comma-separated string of absolute paths to the subdirectories containing a `package.json` file.
 */
String findTestingDirs(String projectFolder) {
    def directoriesToTest = []
    // Use Jenkins' findFiles to search for package.json files in immediate subdirectories /package.json
    def subDirs = this.pipeline.findFiles(glob: "${projectFolder}/*").findAll { it.directory }

    if (subDirs && subDirs.size() > 0) {
        subDirs.each { dir ->
            logMessage("Subdirectory found: ${dir.path}")
        }
    } else {
        logMessage("No subdirectories found in ${projectFolder}")
    }
    // if (packageFiles && packageFiles.size() > 0) {
    //     packageFiles.each { file ->
    //         // Remove '/package.json' to get the parent directory
    //         def dir = file.path.replace('/package.json', '')
    //         logMessage("Directory with package.json: ${dir}")
    //         directoriesToTest.add(dir)
    //     }
    // } else {
    //     logMessage('No directories with package.json found')
    // }

    return directoriesToTest.join(',')
}

/**
 * Installs npm dependencies in the specified testing directories.
 * This function performs an npm audit before installation, processes the audit report using a Python script,
 * and then runs `npm install` to install dependencies.
 *
 * @param testingDirs A comma-separated string of directory paths where npm dependencies need to be installed.
 *                    If null or empty, the function will exit without performing any operations.
 */
void installNpmInTestingDirs(String testingDirs) {
    if (testingDirs == null || testingDirs.isEmpty()) {
        echo "Testing directories don't exist."
        return
    }
    //groovylint-disable-next-line DuplicateStringLiteral
    List<String> testDirs = testingDirs.split(',') as List<String>
    for (String dirPath : testDirs) {
        // Check if directory exists
        def isDir = sh(script: "test -d '${dirPath}'", returnStatus: true) == 0
        if (!isDir) {
            echo "Directory does not exist or is not a directory: ${dirPath}. Skipping..."
            continue
        }

        // Run npm audit before installing dependencies
        String npmAuditCommand = "cd '${dirPath}' && npm audit --json > audit-report.json"
        echo "Running command: ${npmAuditCommand}"
        int exitCode = runCommandReturnStatus(npmAuditCommand) // Run audit first
        if (exitCode != 0) {
            echo "npm audit failed in directory: ${dirPath} with exit code: ${exitCode}. Proceeding with caution."
        }

        // Check and read the audit report
        if (fileExists("${dirPath}/audit-report.json")) {
            echo 'Audit Report Content:'
            echo readFile("${dirPath}/audit-report.json")

            // Call the Python script to process the audit report
            String pythonCommand = """python '${WORKSPACE}/python/npm_audit.py'
            '${COMMIT_HASH}' '${dirPath}/audit-report.json'
            """
            echo "Executing Python script for audit analysis: ${pythonCommand}"
            exitCode = sh(script: pythonCommand, returnStatus: true)

            if (exitCode != 0) {
                echo "npm_audit.py script encountered an issue. Exit code: ${exitCode}"
            }
        } else {
            echo "Audit report not generated for path: ${dirPath}"
        }

        // Run npm install with error handling
        String npmCommand = "cd '${dirPath}' && npm install"
        echo "Running command: ${npmCommand}"
        exitCode = runCommandReturnStatus(npmCommand) // Run npm install
        if (exitCode != 0) {
            echo "npm install failed in directory: ${dirPath} with exit code: ${exitCode}. Skipping further operations."
            continue
        }
    }
}

/**
 * Runs linting in the specified directory using npm.
 * This function checks whether the target directory and its package.json file exist,
 * then executes `npm run lint` using the --prefix option.
 * It returns the exit code from the lint command (0 for success, non-zero for failure).
 *
 * @param testDir The path to the directory where linting should be executed.
 *                If the directory or its package.json file does not exist, the function returns -1.
 * @return The exit code from the lint execution.
 */
int runLintTest(String testDir) {
    // Check whether testDir exists
    def dirExists = (sh(script: "[ -d '${testDir}' ]", returnStatus: true) == 0)
    if (!dirExists) {
        echo "Directory ${testDir} does not exist."
        return -1
    }

    // Check whether package.json exists in testDir
    def pkgExists = (sh(script: "[ -f '${testDir}/package.json' ]", returnStatus: true) == 0)
    if (!pkgExists) {
        echo "package.json not found in ${testDir}."
        return -1
    }

    // Run lint command
    String lintCommand = "npm --prefix '${testDir}' run lint"
    int exitCode = sh(script: lintCommand, returnStatus: true)

    if (exitCode == 0) {
        echo "Linting completed successfully for \"${testDir}\""
    } else {
        echo "Linting failed with exit code ${exitCode}"
    }

    return exitCode
}

/**
 * Runs unit tests in the specified directory using npm.
 * This function checks if the target directory and its package.json file exist,
 * then executes `npm run test` using the --prefix option.
 * It returns the exit code from the test command (0 for success, non-zero for failure).
 *
 * @param testDir The path to the directory where unit tests should be executed.
 *                If the directory or its package.json file does not exist, the function returns -1.
 * @return The exit code from the test execution.
 */
int runUnitTest(String testDir) {
    // Check whether testDir exists
    def dirExists = (sh(script: "[ -d '${testDir}' ]", returnStatus: true) == 0)
    if (!dirExists) {
        echo "Directory ${testDir} does not exist."
        return -1
    }

    // Check whether package.json exists in testDir
    def pkgExists = (sh(script: "[ -f '${testDir}/package.json' ]", returnStatus: true) == 0)
    if (!pkgExists) {
        echo "package.json not found in ${testDir}."
        return -1
    }

    // Run unit test
    String testCommand = "npm --prefix '${testDir}' run test"
    int exitCode = sh(script: testCommand, returnStatus: true)

    if (exitCode == 0) {
        echo "Unit test success with exit code ${exitCode}"
    } else {
        echo "Unit test failed with exit code ${exitCode}"
    }

    return exitCode
}

/**
 * Checks the installed versions of Node.js and NPM, and retrieves the current NPM configuration.
 * This function handles the commands for Linux. since this repo is for Linux specifically.
 *
 * The versions and configuration are echoed to the console for verification.
 */
void checkNodeVersion() {
    try {
        def nodeVersion = sh(script: 'node -v', returnStdout: true).trim()
        def npmVersion = sh(script: 'npm -v', returnStdout: true).trim()
        def npmConfig = sh(script: 'npm config ls', returnStdout: true).trim()

        echo "Node.js version: ${nodeVersion}"
        echo "NPM version: ${npmVersion}"
        echo "NPM config: ${npmConfig}"
    } catch (Exception e) {
        error "An error occurred while checking Node.js and NPM versions: ${e.getMessage()}"
    }
}

/**
 * This is a helper function to run commands based on OS, bat for windows and sh for Linux
 * It will return the status of the command, such as 0 or 1.
 *
 * @param command This is the command to run
 * @param workingDir (Optional) This is the directory to run the command in (default: ".")
 * @return 0 for command success, 1 for command fail.
 */
int runCommandReturnStatus(command, String workingDir = '.') {
    if (isUnix()) {
        return sh(script: "cd \"${workingDir}\" && ${command}", returnStatus: true)
    }
    //Windows must use bat otherwise issues are caused when calling node and npm
    return bat(script: command, returnStatus: true)
}

/**
 * **Overview**
 * This function searches for the file directories of `coverage-summary.json` and `test-results.json`.
 *
 * @param projectDir              Base directory of the project (server or client).
 * @param coverageSummaryFileName Expected to be `"coverage-summary.json"`.
 * @param testSummaryFileName     Expected to be `"test-results.json"`.
 *
 * @return Map
 * <br>&nbsp;&nbsp;&nbsp;&nbsp; - <strong> Failrue </strong> : Returns an empty Map if one or both files are missing.
 * <br>&nbsp;&nbsp;&nbsp;&nbsp; - <strong> Success </strong> : Returns a Map containing the absolute paths of both
 * the coverage and test result files.
 *
 **/
Map retrieveReportSummaryDirs(String projectDir, String coverageSummaryFileName, String testSummaryFileName) {
    logMessage("Trying to find paths of ${coverageSummaryFileName} and ${testSummaryFileName} in the ${projectDir} base directory...")

    // find the path of "coverage-summary.json"
    String coverageSummaryDir = sh(script: "find '${projectDir}' -type f -name '${coverageSummaryFileName}'", returnStdout: true).trim()
    if (!coverageSummaryDir) {
        logMessage("Failed to find coverage summary file: '${coverageSummaryFileName}' in '${projectDir}'")
    }

    // find the path of "test-results.json"
    String testSummaryDir = sh(script: "find '${projectDir}' -type f -name '${testSummaryFileName}'", returnStdout: true).trim()
    if (!testSummaryDir) {
        logMessage("Failed to find test summary file: '${testSummaryFileName}' in '${projectDir}'")
    }

    // Return empty map if either file is not found, otherwise return the map with file paths
    return (!coverageSummaryDir || !testSummaryDir)
           ? [:]
           : [coverageSummaryDir: coverageSummaryDir, testSummaryDir: testSummaryDir]
}

/**
*   Version Control Functions --------------------------------------------------------------------------------------------------------
*   : Because these functions below can be declared as a class and used in a shared library, they are separated as a comment.
**/
enum VersionStatus {

    MAJOR_VERSION_UPDATED('MAJOR'),
    MINOR_VERSION_UPDATED('MINOR'),
    PATCH_VERSION_UPDATED('PATCH'),
    VERSION_OUTDATED('OUTDATED')

    final String label

    VersionStatus(String label) {
        this.label = label
    }

    @Override String toString() {
        return label
    }

}

/**
 * Creates a local versions.json file in the Jenkins workspace using the
 * 'Config File Management' plugin and a predefined config file ID.
 * Logs success or error depending on creation outcome.
 */
boolean createVersionJsonFile() {
    try {
        dir("${env.WORKSPACE}/JsJenkins") {
            // Load and Save 'versions.json' configuration from 'Config File Management' by it's id
            echo "[INFO] Creating ${VERSION_CONFIG_FILE_NAME} file..."
            configFileProvider([configFile(fileId: 'd5fcf779-aec7-40c9-801c-dcb50b396b5d', targetLocation: VERSION_CONFIG_FILE_NAME)]) {
                if (fileExists(VERSION_CONFIG_FILE_NAME)) {
                    echo '[INFO] Successfully versions.json file is created.'
                    return true
                }
                echo "[ERROR] Failed to create versions.json in ${env.WORKSPACE}/JsJenkins"
                return false
            }
        }
    } catch (Exception e) {
        echo "[EXCEPTION] Error during createVersionJsonFile(): ${e.message}"
    }
}

/**
 * Creates a local versions.json file in the Jenkins workspace using the
 * 'Config File Management' plugin and a predefined config file ID.
 * Logs success or error depending on creation outcome.
 */
void initializeVersionJsonFile(String serverContainerName, String clientContainerName) {
    try {
        dir("${env.WORKSPACE}/JsJenkins") {
            if (fileExists(VERSION_CONFIG_FILE_NAME)) {
                echo "[INFO] Initializing ${VERSION_CONFIG_FILE_NAME} file..."

                // Retreive the latest version of container images from ACR
                String latestServerVersion = getLatestContainerVersion(serverContainerName)
                String latestClientVersion = getLatestContainerVersion(clientContainerName)

                List<String> serverParts = latestServerVersion.tokenize(VERSION_SEPERATOR)
                List<String> clientParts = latestClientVersion.tokenize(VERSION_SEPERATOR)

                // Check whether the retreived data following the right version format
                if (serverParts.size() < 3 || clientParts.size() < 3) {
                    error "[ERROR] Invalid version format. Must follow 'major.minor.patch'"
                }

                // Seperately store each patch number
                int serverPatch = serverParts[2].toInteger()
                int clientPatch = clientParts[2].toInteger()

                Map versionJson = [
                    server_patch_version   : serverPatch,
                    client_patch_version   : clientPatch,
                    latest_server_version  : latestServerVersion,
                    latest_client_version  : latestClientVersion,
                    latest_ticket_number   : ''
                ]

                // Serialize the map to JSON string with indentation
                String jsonText = pipeline.writeJSON(json: versionJson, pretty: true, returnText: true)

                // Save to file
                writeFile file: "${VERSION_CONFIG_FILE_NAME}", text: jsonText

                echo "${VERSION_CONFIG_FILE_NAME} initialized with:"
                echo "  - Server patch version : ${serverPatch}"
                echo "  - Client patch version : ${clientPatch}"
                echo "  - Latest server version: ${latestServerVersion}"
                echo "  - Latest client version: ${latestClientVersion}"
            } else {
                echo "[ERROR] ${VERSION_CONFIG_FILE_NAME} not found in ${env.WORKSPACE}/JsJenkins"
            }
        }
    } catch (Exception e) {
        echo "[EXCEPTION] Error during initialize ${VERSION_CONFIG_FILE_NAME} file: ${e.message}"
    }
}

/**
 * Updates an existing versions.json file with the provided version strings
 * and ticket number. Also extracts and updates patch versions from the version strings.
 *
 * @param serverVersion the full server version (format: major.minor.patch)
 * @param clientVersion the full client version (format: major.minor.patch)
 * @param ticketNumber  the ticket number that initiated the version update
 */
void updateVersionsJson(String serverVersion, String clientVersion, String ticketNumber) {
    try {
        dir("${env.WORKSPACE}/JsJenkins") {
            def fileExists = fileExists(VERSION_CONFIG_FILE_NAME)
            if (!fileExists) {
                echo "[ERROR] ${VERSION_CONFIG_FILE_NAME} not found. Cannot update."
                return
            }

            echo "[INFO] Updating ${VERSION_CONFIG_FILE_NAME} file..."

            // Parse patch numbers
            List<String> serverParts = serverVersion.tokenize(VERSION_SEPERATOR)
            List<String> clientParts = clientVersion.tokenize(VERSION_SEPERATOR)

            if (serverParts.size() < 3 || clientParts.size() < 3) {
                error '[ERROR] Invalid version format. Must follow \'Major.Minor.Patch\''
            }

            int serverPatch = serverParts[2].toInteger()
            int clientPatch = clientParts[2].toInteger()

            // Create new JSON object directly
            Map versionJson = [
                server_patch_version   : serverPatch,
                client_patch_version   : clientPatch,
                latest_server_version  : serverVersion,
                latest_client_version  : clientVersion,
                latest_ticket_number   : ticketNumber
            ]

            // Serialize map to JSON string
            String jsonText = pipeline.writeJSON(json: versionJson, pretty: true, returnText: true)

            // Save updated JSON
            writeFile file: "${VERSION_CONFIG_FILE_NAME}", text: jsonText

            echo "[INFO] ${VERSION_CONFIG_FILE_NAME} updated successfully:"
            echo "  - Server patch version : ${serverPatch}"
            echo "  - Client patch version : ${clientPatch}"
            echo "  - Latest server version: ${serverVersion}"
            echo "  - Latest client version: ${clientVersion}"
            echo "  - Ticket number        : ${ticketNumber}"
        }
    } catch (Exception e) {
        echo "[EXCEPTION] Failed to update versions.json: ${e.message}"
    }
}

/**
 * Reads and parses the versions.json file to extract stored patch numbers,
 * latest version strings, and the latest ticket number. Returns this data as a map.
 *
 * @return a map containing:
 *         - server_patch_version
 *         - client_patch_version
 *         - latest_server_version
 *         - latest_client_version
 *         - latest_ticket_number
 */
Map getVersionInfo() {
    def filePath = "${env.WORKSPACE}/JsJenkins/${VERSION_CONFIG_FILE_NAME}"
    def versionInfo = [:]

    try {
        if (fileExists(filePath)) {
            // Load JSON file
            def jsonText = readFile(filePath)
            def versionJson = new JsonSlurper().parseText(jsonText)

            // Store the imformation as a MAP
            versionInfo.server_patch_version = versionJson.server_patch_version
            versionInfo.client_patch_version = versionJson.client_patch_version
            versionInfo.latest_server_version = versionJson.latest_server_version
            versionInfo.latest_client_version = versionJson.latest_client_version
            versionInfo.latest_ticket_number = versionJson.latest_ticket_number

            // Display each component
            echo "Server Patch Version: ${versionInfo.server_patch_version}"
            echo "Client Patch Version: ${versionInfo.client_patch_version}"
            echo "The Latest Client Version: ${versionInfo.latest_server_version}"
            echo "The Latest Server Version: ${versionInfo.latest_client_version}"
            echo "This information was updated by: ${versionInfo.latest_ticket_number} ticket"
        } else {
            echo "[ERROR] File not found: ${filePath}"
        }
    } catch (Exception e) {
        echo "[ERROR] Failed to read or parse ${filePath}: ${e.message}"
    }

    return versionInfo
}

/**
 * Combines major.minor from package.json with patch number,
 * and returns full version and update status.
 *
 * @param projectDir     the directory containing the package.json
 * @param containerName  the container name on Azure ACR
 * @param patchNumber    the patch number to combine
 * @return Map           fullVersion and versionStatus
 */
Map<String, String> getFullVersionAndStatus(String projectDir, String containerName, int patchNumber) {
    Map<String, String> versionInfo = [:]

    // Get major and minor version from package.json
    String versionFromPackage = getPackageJsonVersion(projectDir)
    List<String> versionParts = versionFromPackage.tokenize(VERSION_SEPERATOR)
    String majorVersion = versionParts[0]
    String minorVersion = versionParts[1]

    // Build full version
    String fullVersion = "${majorVersion}.${minorVersion}.${patchNumber}"

    // Determine version change type
    VersionStatus versionStatus = getVersionChangeType(fullVersion, containerName)
    versionInfo.put('versionStatus', versionStatus.label)
    echo "[INFO] Version Update Status: ${versionStatus.label}"

    if (versionStatus == VersionStatus.MAJOR_VERSION_UPDATED) {
        // Initialize Minor and Patch versions to 0 when Major version is updated
        fullVersion = "${majorVersion}.0.0"
    }
    else if (versionStatus == VersionStatus.MINOR_VERSION_UPDATED) {
        // Initialize Patch versions to 0 when Minor version is updated
        fullVersion = "${majorVersion}.${minorVersion}.0"
    }

    // add file fullVersion to Map
    versionInfo.put('fullVersion', fullVersion)
    echo "[INFO] Full Container Version: ${fullVersion}"

    return versionInfo
}

/**
 * Helper function to reduce code reuse, finds the version number of the associated package.json
 *
 * @param projectDir  the path to the directory containing package.json
 * @return String     version in format 'major.minor.patch'
 */
String getPackageJsonVersion(String projectDir) {
    try {
        def version = sh(
            script: "cd ${projectDir} && node -p \"require('./package.json').version\"",
            returnStdout: true
        ).trim()

        if (!version) {
            error '[ERROR] Empty version string from package.json'
        }
        return version
    } catch (Exception e) {
        error "[EXCEPTION] Failed to read version from package.json: ${e.message}"
    }
}

/**
 * Compares a given version with the latest version on ACR and returns the change type.
 *
 * @param projectVersion the local version string (e.g., "1.0.5")
 * @param containerName  the container name in ACR to query
 * @return VersionStatus enum indicating which version part was updated
 */
VersionStatus getVersionChangeType(String projectVersion, String containerName) {
    echo "[INFO] Comparing version with ACR container: ${containerName}"

    try {
        // Get latest version from ACR
        String latestAcrVersion = getLatestContainerVersion(containerName)
        echo "[INFO] Latest version from ACR: ${latestAcrVersion}"

        List<String> acrVersionParts = latestAcrVersion.tokenize(VERSION_SEPERATOR)
        List<String> projectVersionParts = projectVersion.tokenize(VERSION_SEPERATOR)

        if (projectVersionParts.size() < 3 || acrVersionParts.size() < 3) {
            error '[ERROR] Invalid version format.'
        }

        // Parse both versions
        int acrMajor = acrVersionParts[0].toInteger()
        int acrMinor = acrVersionParts[1].toInteger()
        int acrPatch = acrVersionParts[2].toInteger()

        int projectMajor = projectVersionParts[0].toInteger()
        int projectMinor = projectVersionParts[1].toInteger()
        int projectPatch = projectVersionParts[2].toInteger()

        // Compare which version is updated
        if (projectMajor > acrMajor) {
            return VersionStatus.MAJOR_VERSION_UPDATED
        } else if (projectMajor == acrMajor && projectMinor > acrMinor) {
            return VersionStatus.MINOR_VERSION_UPDATED
        } else if (projectMajor == acrMajor && projectMinor == acrMinor && projectPatch > acrPatch) {
            return VersionStatus.PATCH_VERSION_UPDATED
        }
        return VersionStatus.VERSION_OUTDATED
    } catch (Exception e) {
        error "[EXCEPTION] Failed to compare ACR version: ${e.message}"
    }
}

/**
 * Retrieves the latest version tag of a container image from Azure Container Registry.
 *
 * @param containerName the name of the container repository in ACR
 * @return the latest version string (e.g. "1.2.3")
 */
String getLatestContainerVersion(String containerName) {
    try {
        return sh(
            script: """
                sudo az acr repository show-tags --name webbuilds \
                --repository ${containerName} \
                --output tsv | sort -V | tail -n 1
            """,
            returnStdout: true
        ).trim()
    } catch (Exception e) {
        echo "[ERROR] Failed to retrieve latest container version for ${containerName}: ${e.message}"
        return ''
    }
}

/**
 * Builds a Docker image using the provided directory and tags it with the specified version.
 *
 * @param projectDir the project directory containing the Dockerfile
 * @param acrName the Azure Container Registry address
 * @param containerName the name of the container
 * @param projectVersion the version tag to apply to the built image
 */
boolean buildContainer(String projectDir, String acrName, String containerName, String projectVersion) {
    def status = sh(
        script: """
            sudo docker build -t \\
            ${acrName}/${containerName}:${projectVersion} \\
            ${projectDir}/.
        """,
        returnStatus: true
    )

    if (status != 0) {
        echo "[ERROR] Failed to Build ${containerName} Container (exit code: ${status})"
        return false
    }
    return true
}

/**
 * Pushes a Docker image to the specified Azure Container Registry.
 *
 * @param acrName the Azure Container Registry address
 * @param containerName the name of the container
 * @param projectVersion the version tag of the image to push
 */
void deployContainerToACR(String acrName, String containerName, String projectVersion) {
    try {
        sh """
            sudo docker push \\
            ${acrName}/${containerName}:${projectVersion}
        """
    } catch (Exception e) {
        error "[EXCEPTION] Failed to push ${containerName} Container to ACR with error message: ${e.message}"
    }
}

/**
 * Updates a deployed Azure Container App to use a new container image version.
 *
 * @param azResourceGroup the name of the Azure resource group
 * @param acrName the Azure Container Registry address
 * @param containerName the name of the container app
 * @param projectVersion the new image version to deploy
 */
void updateContainerApp(String azResourceGroup, String acrName, String containerName, String projectVersion) {
    try {
        sh """
            sudo az containerapp update \\
            --name ${containerName} \\
            --resource-group ${azResourceGroup} \\
            --image ${acrName}/${containerName}:${projectVersion}
        """
    } catch (Exception e) {
        error "[EXCEPTION] Failed to push ${containerName} Container to ACR with error message: ${e.message}"
    }
}

/**
 * Deletes outdated container images from ACR, retaining:
 *  - One latest version per major version
 *  - The latest major version’s most recent previous minor (if exists)
 *  - The latest patch of the same minor version (if exists)
 *
 * @param latestVersion the latest version string in 'major.minor.patch' format
 * @param containerName the name of the container repository
 */
void deleteOutdatedAcrImages(String latestVersion, String containerName) {
    try {
        List<String> versionList = sh(
            script: """
                az acr repository show-tags --name webbuilds \
                --repository ${containerName} \
                --output tsv | sort -Vr
            """,
            returnStdout: true
        ).trim().readLines()

        if (versionList.isEmpty()) {
            echo "[INFO] No images found in ACR for ${containerName}"
            return
        }

        // Split full version into Major, Minor, and Patch versions based on '.'
        /* groovylint-disable-next-line UnnecessaryCollectCall */
        List<Integer> latestParts = latestVersion.tokenize(VERSION_SEPERATOR).collect { it.toInteger() }
        int latestMajor = latestParts[0]
        int latestMinor = latestParts[1]
        int latestPatch = latestParts[2]

        // Prepare processing variables
        Map<Integer, String> latestPerMajor = [:]
        List<String> deleteCandidates = []

        String previousMinorBackup = null
        String previousPatchBackup = null

        // Process by iterating through the version list retreieved from ACR
        versionList.each { version ->
            /* groovylint-disable-next-line UnnecessaryCollectCall */
            List<Integer> parts = version.tokenize(VERSION_SEPERATOR).collect { it.toInteger() }
            int major = parts[0]
            int minor = parts[1]
            int patch = parts[2]

            // The most recent one of the previous minors for the latest major.
            if ((major == latestMajor) &&
                (minor < latestMinor) &&
                (previousMinorBackup == null)) {
                previousMinorBackup = version
                return // In .each, 'return' keyword works like 'continue'
            }

            // Latest major + latest one of the previous patches for the same minor
            if ((major == latestMajor) &&
                (minor == latestMinor) &&
                (patch < latestPatch)  &&
                (previousPatchBackup == null)) {
                previousPatchBackup = version
                return
            }

            // Maintain one latest version of each major
            if (latestPerMajor.containsKey(major)) {
                deleteCandidates.add(version)
            } else {
                latestPerMajor[major] = version
            }
        }

        // Remove backup candidates from the deletion list
        if (previousMinorBackup) {
            deleteCandidates.remove(previousMinorBackup)
        }

        if (previousPatchBackup) {
            deleteCandidates.remove(previousPatchBackup)
        }

        if (deleteCandidates.isEmpty()) {
            echo '[INFO] No outdated images to delete.'
            return
        }

        // Delete the image
        echo '[INFO] Deleting the following outdated images:'
        deleteCandidates.each { version ->
            echo "[INFO] ${version} will be deleted"
            sh "az acr repository untag --name webbuilds --image ${containerName}:${version}"
        }

        echo '[INFO] Retaining backups:'
        if (previousMinorBackup) {
            echo "- Minor backup: ${previousMinorBackup}"
        }

        if (previousPatchBackup) {
            echo "- Patch backup: ${previousPatchBackup}"
        }
    } catch (Exception e) {
        error "[EXCEPTION] Failed to Delete Container images from ACR: ${e.message}"
    }
}

/**
 * Deletes local Docker images related to a container name by matching its repository name.
 *
 * @param containerName the name (or pattern) of the container to match against local Docker images
 */
void deleteLocalDockerImages(String containerName) {
    try {
        // Retreive all container images that includes 'containerName'
        String imageIds = sh(
            script: """
                sudo docker images --format '{{.Repository}}:{{.Tag}} {{.ID}}' | \
                grep '${containerName}' | \
                awk '{print \$2}' | uniq
            """,
            returnStdout: true
        ).trim()

        if (!imageIds) {
            echo "[INFO] No Docker images found matching: ${containerName}"
            return
        }

        // Delete images one by one by its id
        echo '[INFO] Deleting Generated Local Docker Images...'
        imageIds.readLines().each { id ->
            echo "[INFO] Deleting Docker image: ${id}"
            sh "sudo docker rmi -f ${id}"
        }
    } catch (Exception e) {
        error "[ERROR] Failed to delete Docker images for ${containerName}: ${e.message}"
    }
}
/*--------------------------------------------------------------------------------------------------------------------------*/
return this
