import resource.ShellScripts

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
                    shellScriptHelper(ShellScripts.GIT_SHOW_CURRENT_BRANCH)
                    shellScriptHelper(ShellScripts.GIT_FETCH_BRANCH, [env.GIT_BRANCH])
                    if (isGitIndexLockExists) {
                        shellScriptHelper(ShellScripts.GIT_REMOVE_INDEX_LOCK)
                    }
                    int branchExists = shellScriptHelper(ShellScripts.GIT_CHECK_BRANCH_EXISTS, [env.GIT_BRANCH])
                    if (branchExists != 0) {
                        logger.stepError("Branch ${env.GIT_BRANCH} does not exist in the remote repository.")
                    }
                    shellScriptHelper(ShellScripts.GIT_RESET_HARD_HEAD)
                    shellScriptHelper(ShellScripts.GIT_CLEAN_UNTRACKED)
                    shellScriptHelper(ShellScripts.GIT_CHECKOUT_BRANCH, [env.GIT_BRANCH])
                    shellScriptHelper(ShellScripts.GIT_RESET_HARD_ORIGIN_BRANCH, [env.GIT_BRANCH])
                    shellScriptHelper(ShellScripts.GIT_SHOW_CURRENT_BRANCH)
                    shellScriptHelper(ShellScripts.GIT_PULL)
                } else {
                    // Warning: Delete project dir from workspace to avoid CWD error, then re-clone.
                    dir(env.WORKSPACE) {
                        // See Jenkins doc for deleteDir:
                        // https://www.jenkins.io/doc/pipeline/steps/workflow-basic-steps/#deletedir-recursively-delete-the-current-directory-from-the-workspace
                        deleteDir(env.PROJECT_DIR)
                        shellScriptHelper(ShellScripts.GIT_CLONE_REPOSITORY, [env.GIT_URL, env.PROJECT_DIR])
                    }
                }
            }
        } else {
            shellScriptHelper(ShellScripts.GIT_CLONE_REPOSITORY, [env.GIT_URL, env.PROJECT_DIR])
        }

        logger.stepsGroupEnd(stepsGroupName)

        stepsGroupName = 'Synchronize with Default Branch'
        logger.stepsGroupStart(stepsGroupName)

        dir(env.PROJECT_DIR) {
            String defaultBranch = shellScriptHelper(ShellScripts.GIT_GET_ORIGIN_DEFAULT_BRANCH)
            shellScriptHelper(ShellScripts.GIT_FETCH_ORIGIN)
            int defaultBranchExists = shellScriptHelper(ShellScripts.GIT_CHECK_ORIGIN_BRANCH_EXISTS, [defaultBranch])
            if (defaultBranchExists != 0) {
                logger.stepError("Branch ${defaultBranch} does not exist in the remote repository.")
            }

            int isRemoteBranchAncestorOfHead = shellScriptHelper(ShellScripts.GIT_CHECK_IS_REMOTE_BRANCH_ANCESTOR, [defaultBranch])
            if (isRemoteBranchAncestorOfHead != 0) {
                logger.stepError("The ${env.GIT_BRANCH} branch is not up-to-date with the ${defaultBranch} branch.")
            }

            int mergeStatus = shellScriptHelper(ShellScripts.GIT_MERGE_ORIGIN_BRANCH, [defaultBranch])
            if (mergeStatus != 0) {
                logger.stepError("Failed to merge ${defaultBranch} into ${env.GIT_BRANCH}.")
            }

            String untrackedFiles = shellScriptHelper(ShellScripts.GIT_LFS_LIST_UNTRACKED_FILES)
            if (!untrackedFiles.trim().isEmpty()) {
                shellScriptHelper(ShellScripts.GIT_LFS_FETCH_AND_CHECKOUT)
            }
        }

        logger.stepsGroupEnd(stepsGroupName)

        logger.stageEnd(env.STAGE_NAME)
    }
}
