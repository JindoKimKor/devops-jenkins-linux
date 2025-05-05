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

    static final Closure dockerInfo = {
        [
            script: 'docker info',
            label: 'Print docker info',
            returnStdout: true
        ]
    }

    static final Closure GroovyLint = { String projectDir ->
        [
            returnStatus: true,
            script: """
                echo "Linting Groovy scripts in ${projectDir}/groovy ..."
                npm-groovy-lint \\
                    --failon error \\
                    --no-parse \\
                    --output groovy-lint-report.json \\
                    --config ${projectDir}/.groovylintrc.groovy.json \\
                    ${projectDir}/groovy
            """,
            label: "Lint Groovy scripts in ${projectDir}/groovy"
        ]
    }
}
