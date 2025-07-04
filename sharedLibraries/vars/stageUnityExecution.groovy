import utils.ShellLibrary

def editMode() {
    dir("${REPORT_DIR}") {
        sh 'mkdir -p test_results'
        sh 'mkdir -p coverage_results'
    }
    echo 'Running EditMode tests...'
    dir("${PROJECT_DIR}") {
        String stageName = 'EditMode'
        String errorMassage = 'EditMode tests failed'
        def unityUtil = load("${env.WORKSPACE}/groovy/unityHelper.groovy")
        unityUtil.runUnityStage(stageName, errorMassage)
    }
}

def playMode() {
    echo 'Running PlayMode tests...'
    dir("${PROJECT_DIR}") {
        String stageName = 'PlayMode'
        String errorMassage = 'PlayMode tests failed'
        def unityUtil = load("${env.WORKSPACE}/groovy/unityHelper.groovy")
        unityUtil.runUnityStage(stageName, errorMassage)
    }
}

def coverage() {
    echo 'Running Coverage tests...'
    dir("${PROJECT_DIR}") {
        String stageName = 'Coverage'
        String errorMassage = 'Coverage tests failed'
        def unityUtil = load("${env.WORKSPACE}/groovy/unityHelper.groovy")
        unityUtil.runUnityStage(stageName, errorMassage)
    }
}

def sendTestReports() {
    echo 'Sending test report to Bitbucket.'
    script {
        //publish results to web server
        def generalUtil = load("${env.WORKSPACE}/groovy/generalHelper.groovy")
        generalUtil.publishTestResultsHtmlToWebServer(
            env.FOLDER_NAME,
            env.TICKET_NUMBER,
            "${env.REPORT_DIR}/coverage_results/Report",
            'CodeCoverage'
        )
        shellScriptHelper(ShellLibrary.CreateBitbucketTestReport, [env.WORKSPACE, env.PR_COMMIT, env.REPORT_DIR])
    }
}

def webgl() {
    dir("${PROJECT_DIR}") {
        String stageName = 'Webgl'
        String errorMassage = 'WebGL tests failed'
        def unityUtil = load("${env.WORKSPACE}/groovy/unityHelper.groovy")
        unityUtil.runUnityStage(stageName, errorMassage)
    }
}

def checkLightingAndReflectionFiles() {
    def lightingFilePath = "${env.PROJECT_DIR}/Assets/Scenes/Main Scene/LightingData.asset"
    def reflectionProbeFilePath = "${env.PROJECT_DIR}/Assets/Scenes/Main Scene/ReflectionProbe-0.exr"
    if (!fileExists(lightingFilePath) || !fileExists(reflectionProbeFilePath)) {
        logger.stepWarning(
            """
            If WebGL build has a lighting issue, please check these files:
            1. Lighting file: ${lightingFilePath}
            2. Reflection probe file: ${reflectionProbeFilePath}
            """.stripIndent().trim()
        )
    } else {
        logger.stepInfo('Lighting and Reflection files are present.')
    }
}

def call(String stageName) {
    script {
        logger.stageStart(env.STAGE_NAME)

        if (stageName == 'EditMode') {
            editMode()
        } else if (stageName == 'PlayMode') {
            playMode()
        } else if (stageName == 'Coverage') {
            coverage()
            // Commented out regarding report/webgl server deleted
            // sendTestReports()
        } else if (stageName == 'Webgl') {
            shellScriptHelper(ShellLibrary.CopyWebGLBuilder, [env.PROJECT_DIR])

            checkLightingAndReflectionFiles()

            webgl()
        }

        logger.stageEnd(env.STAGE_NAME)
    }
}
