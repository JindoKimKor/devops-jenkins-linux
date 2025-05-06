import utils.ShellLibrary
import resource.Status

def call() {
    script {
        logger.stageStart(env.STAGE_NAME)

        String stepsGroupName = ''
        // Print docker info for troubleshooting
        shellScriptHelper(ShellLibrary.DockerInfo)

        // === STEPS Group: Lint Groovy Code ===
        stepsGroupName = 'Lint Groovy Code'
        logger.stepsGroupStart(stepsGroupName)
        def imageStr = 'nvuillam/npm-groovy-lint'
        def entrypointStr = '--entrypoint=""'

        // First lint: Groovy scripts
        def exitCodeGroovy = docker.image(imageStr).inside(entrypointStr) {
            def lintReportFile = 'groovy-lint-report.json'
            def lintConfigGroovyFile = "${env.PROJECT_DIR}/.groovylintrc.groovy.json"
            def targetDir = "${env.PROJECT_DIR}/groovy"
            def description = "Lint Groovy scripts in ${targetDir}"

            return shellScriptHelper(
                ShellLibrary.GroovyLint,
                [lintReportFile,
                lintConfigGroovyFile,
                targetDir,
                description]
            )
        }

        // To do: Refactor this code
        if (exitCodeGroovy != 0) {
            echo "Linting errors in Groovy scripts. Calling Python script with 'Fail'."
            sh script: """\
                python '${env.WORKSPACE}/python/Lint_groovy_report.py' \
                '${env.WORKSPACE}/groovy-lint-report.json' \
                '${env.WORKSPACE}/jenkins-lint-report.json' \
                ${env.GIT_COMMIT} \
                Fail '${env.PROJECT_DIR}'
            """.stripIndent()

            // Mark the stage as failed but let the pipeline continue if desired
            catchError(buildResult: Status.BUILD_STATUS.SUCCESS, stageResult: Status.STAGE_STATUS.FAILURE) {
                error("Groovy linting failed (exit code ${exitCodeGroovy})")
            }
        }
        logger.stepsGroupEnd(stepsGroupName)

        // === STEPS Group: Lint Jenkinsfile Code ===
        stepsGroupName = 'Lint Jenkinsfile Code'
        logger.stepsGroupStart(stepsGroupName)
        // Second lint: Jenkinsfiles
        def exitCodeJenkins = docker.image(imageStr).inside(entrypointStr) {
            def lintReportFile = 'jenkins-lint-report.json'
            def lintConfigJenkinsFile = "${env.PROJECT_DIR}/.groovylintrc.jenkins.json"
            def targetDir = "${env.PROJECT_DIR}/DLXJenkins ${env.PROJECT_DIR}/JsJenkins ${env.PROJECT_DIR}/PipelineForJenkins"
            def description = 'Linting Jenkinsfiles in DLXJenkins, JsJenkins, PipelineForJenkins'

            return shellScriptHelper(
                ShellLibrary.GroovyLint,
                [lintReportFile,
                lintConfigJenkinsFile,
                targetDir,
                description]
            )
        }

        // To do: Refactor this code
        if (exitCodeJenkins != 0 || exitCodeGroovy != 0) {
            echo "Linting errors in Jenkinsfiles. Calling Python script with 'Fail'."
            sh script: """\
                python '${env.WORKSPACE}/python/Lint_groovy_report.py' \
                '${env.WORKSPACE}/groovy-lint-report.json' \
                '${env.WORKSPACE}/jenkins-lint-report.json' \
                ${env.GIT_COMMIT} \
                Fail '${env.PROJECT_DIR}'
            """.stripIndent()

            catchError(buildResult: Status.BUILD_STATUS.SUCCESS, stageResult: Status.STAGE_STATUS.FAILURE) {
                error("Jenkinsfile linting failed (exit code ${exitCodeJenkins})")
            }
        } else {
            echo "No Jenkinsfile lint errors. Calling Python script with 'Pass'."
            sh script: """\
                python '${env.WORKSPACE}/python/Lint_groovy_report.py' \
                '${env.WORKSPACE}/groovy-lint-report.json' \
                '${env.WORKSPACE}/jenkins-lint-report.json' \
                ${env.GIT_COMMIT} \
                Pass '${env.PROJECT_DIR}'
            """.stripIndent()
        }
        logger.stepsGroupEnd(stepsGroupName)
        logger.stageEnd(env.STAGE_NAME)
    }
}
