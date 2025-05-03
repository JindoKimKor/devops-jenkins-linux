import resource.ShellScripts

def call() {
    script {
        String stepsGroupName = 'Source Code Management'
        logger.stageStart(env.STAGE_NAME)

        logger.stepsGroupStart(stepsGroupName)

        boolean projectDirectoryExists = fileExists(env.PROJECT_DIR)
        boolean isGitRepo = fileExists("${env.PROJECT_DIR}/.git")
        boolean test = fileExists("${env.PROJECT_DIR}/test")

        echo "projectDirectoryExists: ${projectDirectoryExists}"
        echo "isGitRepo: ${isGitRepo}"
        echo "test: ${test}"

        // if (projectDirectoryExists != 0) {
        //     shellScriptHelper(ShellScripts.GIT_CLONE_REPOSITORY, [env.GIT_URL, env.PROJECT_DIR])
        // } else {

        // }

        logger.stepsGroupEnd(stepsGroupName)

        logger.stageEnd(env.STAGE_NAME)
    }
}
