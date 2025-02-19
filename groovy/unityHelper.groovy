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

    additionalArgs = ['Webgl', 'Rider'].contains(stageName) ? getAdditionalArgs(stageName) : ''

    finalCommand = batchModeBaseCommand
    if (['EditMode', 'PlayMode'].contains(stageName)) {
        finalCommand += " ${testRunArgs} ${codeCoverageArgs}"
    } else if (stageName == 'Coverage') {
        finalCommand += " ${codeCoverageArgs}"
    } else if (['Webgl', 'Rider'].contains(stageName)) {
        finalCommand += " ${additionalArgs}"
    }

    finalCommand = (stageName != 'PlayMode')
        ? (finalCommand + ' -nographics')
        : ('/usr/bin/xvfb-run -a ' + finalCommand)

    finalCommand += (stageName != 'PlayMode' && stageName != 'EditMode') ? ' -quit' : ''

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
