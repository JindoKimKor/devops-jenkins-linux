package utils

/**
 * This class contains all the shell scripts that are used in the pipeline.
 */
class ShellLibrary {

    static final Closure PrintJenkinsEnv = {
        [
            script: 'env',
            label: 'Print all Jenkins environment variables',
            returnStdout: true
        ]
    }

    /**
     * This ShellScript will be deprecated in the future, because of the Jenkins 'fileExists' function
     */
    static final Closure FindProjectDirectory = { String workingDir, String projectType ->
        [
            script: "/usr/bin/find \"${workingDir}\" -type d -name ${projectType}",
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
            script: """npm-groovy-lint \\
                    --failon error \\
                    --no-parse \\
                    --output ${lintReportFile} \\
                    --config ${lintConfigFile} \\
                    ${targetDir}""",
            label: "${description}"
        ]
    }

    static final Closure GetUnityExecutable = { String workspace, String projectDir ->
        [
            script: "python '${workspace}/python/get_unity_version.py' '${projectDir}' executable-path",
            returnStdout: true,
            label: 'Get Unity executable path'
        ]
    }

}
