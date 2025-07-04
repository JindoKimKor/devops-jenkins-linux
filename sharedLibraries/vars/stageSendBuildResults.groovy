import utils.ShellLibrary

def sendBuildResults() {
    echo 'Sending build results to Bitbucket.'
    script {
        //publish results to web server
        def generalUtil = load("${env.WORKSPACE}/groovy/generalHelper.groovy")
        generalUtil.publishBuildResultsToWebServer(
            env.FOLDER_NAME,
            env.TICKET_NUMBER,
            "${env.PROJECT_DIR}/Builds",
            "${env.REPORT_DIR}/build_project_results"
        )
    }
}

def call() {
    script {
        shellScriptHelper(
            ShellLibrary.UploadWebGLBuildToWebStorageContainer,
            [
                "${env.PR_PROJECT}/${env.PR_BRANCH}",
                "${env.PROJECT_DIR}/Builds"
            ]
        )

        shellScriptHelper(
            ShellLibrary.CreateBitbucketBuildReport,
            [
                env.WORKSPACE,
                env.PR_COMMIT,
                "${env.REPORT_DIR}/build_project_results/*.log",
                (env.DEBUG_MODE?.toUpperCase() == 'Y') ? '' : '--debug'
            ]
        )

    // sendBuildResults()
    }
}
