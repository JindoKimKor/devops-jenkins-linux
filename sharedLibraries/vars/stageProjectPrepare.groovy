import utils.GitLibrary

def call() {
    script {
        String stepsGroupName = ''
        logger.stageStart(env.STAGE_NAME)

        stepsGroupName = 'Checkout & Clean Project Workspace'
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
                    shellScriptHelper(GitLibrary.SHOW_CURRENT_BRANCH)
                    shellScriptHelper(GitLibrary.FETCH_BRANCH, [env.GIT_BRANCH])
                    if (isGitIndexLockExists) {
                        shellScriptHelper(GitLibrary.REMOVE_INDEX_LOCK)
                    }
                    int branchExists = shellScriptHelper(GitLibrary.CHECK_BRANCH_EXISTS, [env.GIT_BRANCH])
                    if (branchExists != 0) {
                        logger.stepError("Branch ${env.GIT_BRANCH} does not exist in the remote repository.")
                    }
                    shellScriptHelper(GitLibrary.RESET_HARD_HEAD)
                    shellScriptHelper(GitLibrary.CLEAN_UNTRACKED)
                    shellScriptHelper(GitLibrary.CHECKOUT_BRANCH, [env.GIT_BRANCH])
                    shellScriptHelper(GitLibrary.RESET_HARD_ORIGIN_BRANCH, [env.GIT_BRANCH])
                    shellScriptHelper(GitLibrary.SHOW_CURRENT_BRANCH)
                    shellScriptHelper(GitLibrary.PULL)
                } else {
                    // Warning: Delete project dir from workspace to avoid CWD error, then re-clone.
                    dir(env.WORKSPACE) {
                        // See Jenkins doc for deleteDir:
                        // https://www.jenkins.io/doc/pipeline/steps/workflow-basic-steps/#deletedir-recursively-delete-the-current-directory-from-the-workspace
                        deleteDir(env.PROJECT_DIR)
                        shellScriptHelper(GitLibrary.CLONE_REPOSITORY, [env.GIT_URL, env.PROJECT_DIR])
                    }
                }
            }
        } else {
            shellScriptHelper(GitLibrary.CLONE_REPOSITORY, [env.GIT_URL, env.PROJECT_DIR])
        }

        logger.stepsGroupEnd(stepsGroupName)

        stepsGroupName = 'Synchronize with Default Branch'
        logger.stepsGroupStart(stepsGroupName)

        dir(env.PROJECT_DIR) {
            String defaultBranch = shellScriptHelper(GitLibrary.GET_ORIGIN_DEFAULT_BRANCH)
            shellScriptHelper(GitLibrary.FETCH_ORIGIN)
            int defaultBranchExists = shellScriptHelper(GitLibrary.CHECK_ORIGIN_BRANCH_EXISTS, [defaultBranch])
            if (defaultBranchExists != 0) {
                logger.stepError("Branch ${defaultBranch} does not exist in the remote repository.")
            }

            int isRemoteBranchAncestorOfHead = shellScriptHelper(GitLibrary.CHECK_IS_REMOTE_BRANCH_ANCESTOR, [defaultBranch])
            if (isRemoteBranchAncestorOfHead != 0) {
                logger.stepError("The ${env.GIT_BRANCH} branch is not up-to-date with the ${defaultBranch} branch.")
            }

            int mergeStatus = shellScriptHelper(GitLibrary.MERGE_ORIGIN_BRANCH, [defaultBranch])
            if (mergeStatus != 0) {
                logger.stepError("Failed to merge ${defaultBranch} into ${env.GIT_BRANCH}.")
            }

            String untrackedFiles = shellScriptHelper(GitLibrary.LFS_LIST_UNTRACKED_FILES)
            if (!untrackedFiles.trim().isEmpty()) {
                shellScriptHelper(GitLibrary.LFS_FETCH_AND_CHECKOUT)
            }
        }

        logger.stepsGroupEnd(stepsGroupName)

        logger.stageEnd(env.STAGE_NAME)
    }
}
