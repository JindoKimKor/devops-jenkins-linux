def editMode() {
    script {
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
}
