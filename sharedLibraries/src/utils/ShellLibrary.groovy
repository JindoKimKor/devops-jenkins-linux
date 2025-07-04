package utils

/**
 * Defines reusable shell script execution parameters as static final Maps.
 * Each Map represents the configuration for a specific shell command execution
 * via the shellScriptHelper library.
 *
 * == Map Schema ==
 *
 * When defining a new script map, the following keys should be used:
 *
 * === Required Keys ===
 * - script: (String) The shell command or script content to execute. Must not be null or empty.
 * - label:  (String) A descriptive label shown in Jenkins build logs for this step. Must not be null or empty.
 *
 * === Optional Recognized Keys ===
 * - returnStdout: (Boolean) If true, the standard output of the script is returned as a String.
 * Defaults to false. Mutually exclusive with returnStatus and returnStderr.
 * - returnStatus: (Boolean) If true, the exit status code of the script is returned as an Integer.
 * Defaults to false. Mutually exclusive with returnStdout and returnStderr.
 * - returnStderr: (Boolean) If true, the standard error output of the script is returned as a String.
 * Defaults to false. Mutually exclusive with returnStdout and returnStatus.
 * - encoding:     (String) The character encoding for the script execution (e.g., 'UTF-8').
 * If null or omitted, Jenkins' default encoding is used.
 *
 * === Constraints ===
 * - Only one of 'returnStdout', 'returnStatus', or 'returnStderr' can be set to true for a single execution.
 * The helper library (`shellScriptHelper`) should enforce this.
 *
 * If You'd like to see more details about the sh step, please visit:
 * https://www.jenkins.io/doc/pipeline/steps/workflow-durable-task-step/#sh-shell-script
 */

class ShellLibrary {

    static final Closure PrintJenkinsEnv = {
        [
            script: 'env',
            label: 'Print all Jenkins environment variables',
            returnStdout: true
        ]
    }

    static final Closure FindPRJobDirectory = {
        String workingDir,
        String prBranch ->
        [
            script: """
            find ${workingDir} -type d -path '*/PRJob/${prBranch}'
            """.stripIndent().trim(),
            label: "Search for 'PRJob/${prBranch}' directory in '${workingDir}'",
            returnStdout: true
        ]
    }

    /**
     * This ShellScript will be deprecated in the future, because of the Jenkins 'fileExists' function
     */
    static final Closure FindProjectDirectory = {
        String workingDir,
        String projectType ->
        [
            script: """
            /usr/bin/find \"${workingDir}\" -type d -name ${projectType}
            """.stripIndent().trim(),
            label: "Search for '${projectType}' directory in '${workingDir}'",
            returnStatus: true
        ]
    }

    static final Closure DockerInfo = {
        [
            script: 'docker info',
            label: 'Print docker info',
            returnStdout: true
        ]
    }

    static final Closure GroovyLint = {
        String lintReportFile,
        String lintConfigFile,
        String targetDir,
        String description ->
        [
            returnStatus: true,
            script: """
            npm-groovy-lint \\
            --failon error \\
            --no-parse \\
            --output ${lintReportFile} \\
            --config ${lintConfigFile} \\
            ${targetDir}""".stripIndent().trim(),
            label: "${description}"
        ]
    }

    static final Closure GetUnityExecutable = {
        String workspace,
        String projectDir ->
        [
            script: "python '${workspace}/python/get_unity_version.py' '${projectDir}' executable-path",
            returnStdout: true,
            label: 'Get Unity executable path'
        ]
    }

    static final Closure CreateLintingResultsDir = {
        String workingDir ->
        [
            script: "mkdir -p '${workingDir}/linting_results'",
            label: 'Create linting results directory',
            returnStatus: true
        ]
    }

    static final Closure CopyWebGLBuilder = {
        String projectDir ->
        [
            script: """
            mkdir -p '${projectDir}/Assets/Editor'
            cp Builder.cs '${projectDir}/Assets/Editor'
            """.stripIndent().trim(),
            label: 'Copy WebGL Builder to project directory',
            returnStatus: true
        ]
    }

    static final Closure CopyLintConfig = {
        String workingDir,
        String projectDir ->
        [
            script: "cp -f '${workingDir}/Bash/.editorconfig' '${projectDir}'",
            label: 'Copy .editorconfig to project directory',
            returnStatus: true
        ]
    }

    static final Closure LintUnity = {
        String workingDir,
        String projectDir,
        String reportDir ->
        [
            script: """
            sh '${workingDir}/Bash/Linting.bash' \\
            '${projectDir}' \\
            '${reportDir}/linting_results'
            """.stripIndent().trim(),
            returnStatus: true,
            label: 'Lint Unity project'
        ]
    }

    static final Closure ExecutePythonStatusReport = {
        String workingDir,
        String projectDir,
        String reportDir,
        String status,
        String commit ->
        [
            script: """
            python '${workingDir}/python/linting_error_report.py' \\
            '${reportDir}/linting_results/format-report.json' \\
            ${commit} \\
            ${status} \\
            '${projectDir}'
            """.stripIndent().trim(),
            returnStdout: true,
            label: 'Execute Python status report'
        ]
    }

    static final Closure CreateBitbucketBuildReport = {
        String workspace,
        String commit,
        String logPath,
        String debugMode ->
        [
            script: """
            python '${workspace}/python/create_bitbucket_webgl_build_report.py' \\
            '${commit}' \\
            '${logPath}' \\
            '${debugMode}'
            """.stripIndent().trim(),
            returnStatus: true,
            label: 'Create Bitbucket build report'
        ]
    }

    static final Closure CreateBitbucketTestReport = {
        String workspace,
        String commitHash,
        String reportDir ->
        [
            script: """
            python '${workspace}/python/create_bitbucket_test_report.py' \
            '${commitHash}' \
            '${reportDir}'
            """.stripIndent().trim(),
            returnStatus: true,
            label: 'Create Bitbucket test report'
        ]
    }

    static final Closure SonarqubeScanner = {
        String scannerLauncher,
        String sonarProjectKey,
        String sonarHostUrl,
        String sonarSources,
        String sonarLogLevel,
        String sonarVerbose,
        String sonarLangPatternsGroovy,
        String sonarExclusions,
        String sonarPythonVersion,
        String sonarTests,
        String sonarTestInclusions ->
        [
            script: """
            ${scannerLauncher} \
            -Dsonar.projectKey=${sonarProjectKey} \
            -Dsonar.host.url=${sonarHostUrl} \
            -Dsonar.sources=${sonarSources} \
            -Dsonar.log.level=${sonarLogLevel} \
            -Dsonar.verbose=${sonarVerbose} \
            -Dsonar.lang.patterns.grvy="${sonarLangPatternsGroovy}" \
            -Dsonar.exclusions="${sonarExclusions}" \
            -Dsonar.python.version=${sonarPythonVersion} \
            -Dsonar.tests=${sonarTests} \
            -Dsonar.test.inclusions=${sonarTestInclusions}
            """.stripIndent().trim(),
            returnStatus: true,
            label: 'Sonarqube scanner'
        ]
    }

    static final Closure UploadWebGLBuildToWebStorageContainer = { 
        String destinationPath,
        String sourceDir ->
        [
            script: """
                az storage blob upload-batch \
                --account-name devopstempblob \
                --destination '\$web' \
                --destination-path '${destinationPath}' \
                --source '${sourceDir}' \
                --overwrite true
            """.stripIndent().trim(),
            returnStatus: true,
            label: 'Upload WebGL build to static website container'
        ]
    }

}
