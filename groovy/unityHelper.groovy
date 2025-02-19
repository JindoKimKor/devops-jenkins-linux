import groovy.json.JsonSlurper
import hudson.FilePath
import hudson.AbortException

/**
 * This function encapsulates the calling of our helper python script which will create and send
 * the results of the Unity tests back to the BitBucket PR for developers to read.
 *
 * @param workspace The workspace directory where the Jenkins Files and Project Files are located.
 * @param reportDir The directory that holds the test reports.
 * @param commitHash The short commit hash that triggered this pipeline run.
 */
def sendTestReport(workspace, reportDir, commitHash) {
    sh "python \'${workspace}/python/create_bitbucket_test_report.py\' \'${commitHash}\' \'${reportDir}\'"
}

/**
 * Parses a log file to identify errors using a Python script.
 * This function calls a helper Python script to analyze the specified log file
 * and returns the output from the script.
 *
 * @param logPath The path to the log file that needs to be analyzed for errors.
 * @return The output from the Python script, which contains the analysis results.
 */
def parseLogsForError(logPath) {
    return sh(script: "python \'${workspace}/python/get_unity_failure.py\' \'${logPath}\'", returnStdout: true)
}

/**
 * Retrieves the path to the Unity executable for the specified project directory.
 * If the Unity executable is not found locally, the function attempts to install the required Unity version
 * and WebGL Build Support using Unity Hub.
 *
 * @param workspace The workspace directory where the Jenkins Files and Project Files are located
 * @param projectDir The project directory for which the Unity executable path is required.
 * @return The path to the Unity executable as a string.
 * @throws Exception If an error occurs during the retrieval or installation of the Unity executable.
 */
def getUnityExecutable(workspace, projectDir) {
    try {
        def unityExecutable = sh(script: "python '${workspace}/python/get_unity_version.py' '${projectDir}' executable-path", returnStdout: true).trim()
        if (!fileExists(unityExecutable)) {
            def version = sh(script: "python '${workspace}/python/get_unity_version.py' '${projectDir}' version", returnStdout: true).trim()
            def revision = sh(script: "python '${workspace}/python/get_unity_version.py' '${projectDir}' revision", returnStdout: true).trim()

            echo "Unity Editor version ${version} not found. Attempting installation..."
            def installCommand = "\"C:\\Program Files\\Unity Hub\\Unity Hub.exe\" -- --headless install --version ${version} --changeset ${revision}"
            def exitCode = sh(script: installCommand, returnStatus: true)
            if (exitCode != 0) {
                error("Failed to install Unity Editor version ${version}.")
            }

            echo 'Installing WebGL Build Support...'
            def webglInstallCommand = "\"C:\\Program Files\\Unity Hub\\Unity Hub.exe\" -- --headless install-modules --version ${version} -m webgl"
            exitCode = sh(script: webglInstallCommand, returnStatus: true)
            if (exitCode != 0) {
                error("Failed to install WebGL Build Support for Unity version ${version}.")
            }
        }
        return unityExecutable
    } catch (Exception e) {
        error("An error occurred while retrieving or installing Unity executable: ${e.getMessage()}")
    }
}

/**
 * Runs a Unity project's tests for a specified test type with optional code coverage and test reporting.
 * This function executes Unity tests in batch mode and provides options for logging, code coverage,
 * and error handling based on the deployment type.
 *
 * @param unityExecutable The path to the Unity executable to be used for running the tests.
 * @param reportDir The directory where test result logs and reports will be stored.
 * @param projectDir The directory of the Unity project to be tested.
 * @param testType The type of tests to run (e.g., "EditMode" or "PlayMode").
 * @param enableReporting A boolean flag indicating whether code coverage and test reporting should be enabled.
 * @param deploymentBuild A boolean flag indicating whether to fail the build pipeline on test failure.
 *                        If true, the build pipeline will abort on test failures; otherwise, it will proceed.
 */
def runUnityTests(unityExecutable, reportDir, projectDir, testType, enableReporting, deploymentBuild) {
    // Define the log file path for the test results
    def logFile = "${reportDir}/test_results/${testType}-tests.log"

    // Function to get report settings based on whether reporting is enabled
    def getReportSettings = { rDir, tType, eReporting ->
        if (eReporting) {
            // Return settings for test results, code optimization, and code coverage
            return """ \
            -testResults ${rDir}/test_results/${tType}-results.xml \
            -debugCodeOptimization \
            -enableCodeCoverage \
            -coverageResultsPath ${rDir}/coverage_results \
            -coverageOptions useProjectSettings"""
        } else {
            // Return settings for test results and code optimization only
            return """ \
            -testResults ${rDir}/test_results/${tType}-results.xml \
            -debugCodeOptimization"""
        }
    }

    // Function to construct flags for the Unity test execution command
    def getFlags = { pDir, tType, lFile, rSettings ->
        def flags = "-projectPath ${pDir} \
            -batchmode \
            -testPlatform ${tType} \
            -runTests \
            -logFile ${lFile}${rSettings}"

        // Add specific flags based on the test type
        if (tType == 'EditMode') {
            flags += ' -nographics'
        }
        return flags
    }

    // Function to handle the exit code from the Unity test execution
    def handleExitCode = { eCode, dBuild ->
        if (eCode != 0) {
            if (dBuild) {
                // If deployment build, fail the build with an error
                error("Test failed with exit code ${eCode}. Check the log file for more details.")
                sh "exit ${eCode}"
            }
            // Catch error and mark the build as failed
            catchError(buildResult: 'FAILURE', stageResult: 'FAILURE') {
                error("Test failed with exit code ${eCode}. Check the log file for more details.")
            }
        }
    }

    // Get the report settings based on the parameters
    def reportSettings = getReportSettings(reportDir, testType, enableReporting)
    // Get the flags for the Unity command
    def flags = getFlags(projectDir, testType, logFile, reportSettings)

    def exitCode = ''
    // Execute Unity tests based on the test type
    if (testType == 'EditMode') {
        exitCode = sh(script: """${unityExecutable} ${flags}""", returnStatus: true)
    }
    else if (testType == 'PlayMode') {
        // Use xvfb-run for PlayMode tests to handle graphical requirements
        unityExecutable = "/usr/bin/xvfb-run -a ${unityExecutable}"
        exitCode = sh(script: """${unityExecutable} ${flags}""", returnStatus: true)
    }

    // Handle the exit code from the test execution
    handleExitCode(exitCode, deploymentBuild)
}

/**
 * Builds a Unity project targeting the WebGL platform.
 * This function runs Unity in batch mode to build the specified project and logs the build process.
 *
 * @param reportDir The directory where the build logs and results will be stored.
 * @param projectDir The directory of the Unity project to be built.
 * @param unityExecutable The path to the Unity executable to use for building the project.
 * @throws Exception If the build process fails, the function exits with the corresponding error code.
 */
def buildProject(reportDir, projectDir, unityExecutable) {
    def logFile = "${reportDir}/build_project_results/build_project.log"

    def exitCode = sh(script:"""\"${unityExecutable}\" \
        -quit \
        -batchmode \
        -nographics \
        -projectPath \"${projectDir}\" \
        -logFile \"${logFile}\" \
        -buildTarget WebGL \
        -executeMethod Builder.BuildWebGL""", returnStatus: true)

    if (exitCode != 0) {
        sh "exit ${exitCode}"
    }
}

void runUnityStage(String stageName, String errorMessage) {
    int exitCode = -1
    try {
        exitCode = runUnityBatchMode(UNITY_EXECUTABLE, PROJECT_DIR, REPORT_DIR, stageName)
    } catch (Exception e) {
        echo "Exception type: ${e.class.name}"
        echo "Stack trace: ${e.getStackTrace().join('\n')}"
        error "${errorMessage}: ${e.message}"
    }

    if (exitCode != 0) {
        error "${stageName} Unity batch mode failed with exit code: ${exitCode}"
    } else {
        echo "${stageName} completed successfully."
    }
}

int runUnityBatchMode(String unityExecutable, String projectDirectory, String reportDirectory, String stageName) {
    String batchModeBaseCommand = ''
    String logFilePath = ''
    String logFileUrl = ''
    String testRunArgs = ''
    String codeCoverageArgs = ''
    String additionalArgs = ''
    String finalCommand = ''
    String logMessage = ''

    echo "stageName: ${stageName}"
    Closure setLogFilePathAndUrl = { String prBranch, String reportDir, String stage ->
        String jobName = CI_PIPELINE == 'true' ? 'PRJob' : 'DeploymentJob'

        Map logConfig = [
            EditMode: [
                path: "${reportDir}/test_results/${stage}-tests.log",
                url: "${env.BUILD_URL}execution/node/3/ws/${jobName}/${prBranch}/test_results/${stage}-tests.log"
            ],
            PlayMode: [
                path: "${reportDir}/test_results/${stage}-tests.log",
                url: "${env.BUILD_URL}execution/node/3/ws/${jobName}/${prBranch}/test_results/${stage}-tests.log"
            ],
            Coverage: [
                path: "${reportDir}/coverage_results/coverage_report.log",
                url: "${env.BUILD_URL}execution/node/3/ws/${jobName}/${prBranch}/coverage_results/coverage_report.log"
            ],
            Webgl: [
                path: "${reportDir}/build_project_results/build_project.log",
                url: "${env.BUILD_URL}execution/node/3/ws/${jobName}/${prBranch}/build_project_results/build_project.log"
           ],
            Rider: [
                path: "${reportDir}/batchmode_results/batch_mode_execution.log",
                url: "${env.BUILD_URL}execution/node/3/ws/${jobName}/${prBranch}/batchmode_results/batch_mode_execution.log"
            ]
        ]

        if (!logConfig.containsKey(stage)) {
            throw new IllegalArgumentException("Invalid stageName: ${stage}. Valid options are 'EditMode', 'PlayMode', 'Coverage', 'Webgl', or 'Rider'.")
        }
            logFilePath = logConfig[stage].path
            logFileUrl = logConfig[stage].url
    }

    Closure<String> getTestRunArgs = { String reportDir, String stage ->
        return "-testPlatform ${stage} \
        -runTests \
        -testResults ${reportDir}/test_results/${stage}-results.xml"
    }

    Closure<String> getAdditionalArgs = { String stage ->
        Map argsMap = [
            Webgl: '-buildTarget WebGL -executeMethod Builder.BuildWebGL',
            Rider: '-executeMethod Packages.Rider.Editor.RiderScriptEditor.SyncSolution'
        ]
        return argsMap[stage] ?: ''
    }

    setLogFilePathAndUrl(PR_BRANCH, reportDirectory, stageName)

    batchModeBaseCommand = "${unityExecutable} \
        -projectPath ${projectDirectory} \
        -batchmode \
        -logFile ${logFilePath}"

    testRunArgs = ['EditMode', 'PlayMode'].contains(stageName) ? getTestRunArgs(reportDirectory, stageName) : ''

    codeCoverageArgs = ['EditMode', 'PlayMode', 'Coverage'].contains(stageName) ? getCodeCoverageArguments(projectDirectory, reportDirectory, stageName) : ''

    additionalArgs = ['Webgl', 'Rider'].contains(stageName) ? getAdditionalArgs() : ''

    if (['EditMode', 'PlayMode'].contains(stageName)) {
        finalCommand = "${batchModeBaseCommand} ${testRunArgs} ${codeCoverageArgs}"
    } else if (stageName == 'Coverage') {
        finalCommand = "${batchModeBaseCommand} ${codeCoverageArgs}"
    } else if (['Webgl', 'Rider'].contains(stageName)) {
        finalCommand = "${batchModeBaseCommand} ${additionalArgs}"
    }

    echo "batchModeBaseCommand: ${batchModeBaseCommand}"
    echo "testRunArgs: ${testRunArgs}"
    echo "codeCoverageArgs: ${codeCoverageArgs}"

    finalCommand = (stageName != 'PlayMode')
        ? (finalCommand + ' -nographics')
        : ('/usr/bin/xvfb-run -a ' + finalCommand)

    finalCommand = (stageName != 'PlayMode' && stageName != 'EditMode')
        ? (finalCommand + ' -quit')
        : finalCommand

    int exitCode = sh(script: "${finalCommand}", returnStatus: true)

    logMessage = "${stageName} Unity Batch-Mode Log file link: ${logFileUrl}"

    echo logMessage

    return exitCode
}

String getCodeCoverageArguments(String projectDirectory, String reportDirectory, String stageName) {
    String coverageResultPath = "${reportDirectory}/coverage_results"

    String codeCoverageBaseArgs = "-enableCodeCoverage \
    -debugCodeOptimization \
    -coverageResultsPath ${coverageResultPath}"

    String coverageOptionsKeyAndValue = ''

    String assemblyFiltersValue = ''

    Closure<String> fetAsmdefFileName = { String projectDir ->
        // Define the target directory: ${projectDir}/Assets/Scripts
        String targetDir = "${projectDir}/Assets/Scripts"
        // Create a FilePath object for the target directory
        FilePath scriptsDir = new FilePath(new File(targetDir))
        // List only .asmdef files in the target directory (non-recursive)
        FilePath[] files = scriptsDir.list('*.asmdef')
        // Check if any .asmdef files were found
        if (files.length > 0) {
            // Return the name of the first .asmdef file without the extension
            return files[0].getName().replace('.asmdef', '')
        }
        // Return an empty string if no .asmdef files are found
        return ''
    }

    assemblyFiltersValue = fetAsmdefFileName(projectDirectory)

    coverageOptionsKeyAndValue = fetCoverageOptionsKeyAndValue(assemblyFiltersValue, projectDirectory, stageName)

    return "${codeCoverageBaseArgs} ${coverageOptionsKeyAndValue}"
}

String fetCoverageOptionsKeyAndValue(String assemblyName, String projectDir, String stageName) {
    String assemblyFiltersOption = "assemblyFilters:${assemblyName}"
    String coverageOptions = ''

    if (['EditMode', 'PlayMode'].contains(stageName)) {
        String codeCoverageSettingsFilePath = "${projectDir}/ProjectSettings/Packages/com.unity.testtools.codecoverage/Settings.json"
        String sourcePathsOptionKeyAndValue = "sourcePaths:${projectDir}"
        String pathFiltersOptionKey = 'pathFilters:'
        String pathsToIncludeOptionValue = '+Assets/Scripts/**'
        String pathsToExcludeOptionRawValue = ''
        String pathsToExcludeOptionValue = ''

        try {
            JsonSlurper jsonSlurper = new JsonSlurper()
            String codeCoverageSettingsContent = new File(codeCoverageSettingsFilePath).text
            echo "codeCoverageSettingsContent: ${codeCoverageSettingsContent}"
            Map codeCoverageSettingsJsonObject = (Map) jsonSlurper.parseText(codeCoverageSettingsContent)
            println "codeCoverageSettingsJsonObject: ${codeCoverageSettingsJsonObject}"
            List<Map> codeCoverageSettingItem = (List<Map>) (codeCoverageSettingsJsonObject.m_Dictionary?.m_DictionaryValues ?: [])
            println "codeCoverageSettingItem: ${codeCoverageSettingItem}"
            Map pathsToExcludeItem = codeCoverageSettingItem.find { it.key == 'PathsToExclude' }
            println "pathsToExcludeItem: ${pathsToExcludeItem}"
            if (pathsToExcludeItem != null) {
                Map pathsToExcludeValueObject = jsonSlurper.parseText(pathsToExcludeItem.value)
                pathsToExcludeOptionRawValue = pathsToExcludeValueObject.m_Value?.trim() ?: ''
                println "pathsToExcludeOptionRawValue: ${pathsToExcludeOptionRawValue}"
                if (pathsToExcludeOptionRawValue) {
                    pathsToExcludeOptionValue = pathsToExcludeOptionRawValue.replace('{ProjectPath}/', '-')
                    println "pathsToExcludeOptionValue: ${pathsToExcludeOptionValue}"
                }
            }
        } catch (Exception e) {
            println "Error parsing JSON file: ${e.message}"
        }

        if (pathsToExcludeOptionValue != '') {
            coverageOptions = "-coverageOptions \"${assemblyFiltersOption};${sourcePathsOptionKeyAndValue};${pathFiltersOptionKey}${pathsToIncludeOptionValue},${pathsToExcludeOptionValue}\""
        } else {
            coverageOptions = "-coverageOptions \"${assemblyFiltersOption};${sourcePathsOptionKeyAndValue};${pathFiltersOptionKey}${pathsToIncludeOptionValue}\""
        }
    } else if (stageName == 'Coverage') {
        coverageOptions = "-coverageOptions \"${assemblyFiltersOption};generateHtmlReport;generateBadgeReport\""
    }
    println "coverageOptions: ${coverageOptions}"
    return coverageOptions
}

return this
