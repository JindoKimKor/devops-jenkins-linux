import resource.ShellScripts

def call() {
    script {
        String stepsGroupName = 'Source Code Management'
        logger.stageStart(env.STAGE_NAME)

        logger.stepsGroupStart(stepsGroupName)

        boolean isProjectDirectoryExists = fileExists(env.PROJECT_DIR)
        logger.stepInfo("Project directory exists: ${isProjectDirectoryExists}")
        boolean hasGitDirectory = fileExists("${env.PROJECT_DIR}/.git")
        logger.stepInfo("Has git directory: ${hasGitDirectory}")
        boolean isGitIndexLockExists = fileExists("${env.PROJECT_DIR}/.git/index.lock")
        logger.stepInfo("Has git index lock file: ${isGitIndexLockExists}")

        if (isProjectDirectoryExists) {
            dir(env.PROJECT_DIR) {
                logger.stepInfo("Project directory: ${env.PROJECT_DIR}")
                if (hasGitDirectory) {
                    String currentBranch = shellScriptHelper(ShellScripts.GIT_SHOW_CURRENT_BRANCH)
                    logger.stepInfo("Current branch: ${currentBranch}")
                    shellScriptHelper(ShellScripts.GIT_FETCH_BRANCH, [env.GIT_BRANCH])
                    if (isGitIndexLockExists) { shellScriptHelper(ShellScripts.GIT_REMOVE_INDEX_LOCK) }
                } else {

                }
            }
        } else {
            shellScriptHelper(ShellScripts.GIT_CLONE_REPOSITORY, [env.GIT_URL, env.PROJECT_DIR])
        }

        logger.stepsGroupEnd(stepsGroupName)

        logger.stageEnd(env.STAGE_NAME)
    }
}
