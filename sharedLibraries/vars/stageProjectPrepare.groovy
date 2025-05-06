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
                    shellScriptHelper(GitLibrary.ShowCurrentBranch)
                    shellScriptHelper(GitLibrary.FetchBranch, [env.GIT_BRANCH])
                    if (isGitIndexLockExists) {
                        shellScriptHelper(GitLibrary.RemoveIndexLock)
                    }
                    int branchExists = shellScriptHelper(GitLibrary.CheckBranchExists, [env.GIT_BRANCH])
                    if (branchExists != 0) {
                        logger.stepError("Branch ${env.GIT_BRANCH} does not exist in the remote repository.")
                    }
                    shellScriptHelper(GitLibrary.ResetHardHead)
                    shellScriptHelper(GitLibrary.CleanUntracked)
                    shellScriptHelper(GitLibrary.CheckoutBranch, [env.GIT_BRANCH])
                    shellScriptHelper(GitLibrary.ResetHardOriginBranch, [env.GIT_BRANCH])
                    shellScriptHelper(GitLibrary.ShowCurrentBranch)
                    shellScriptHelper(GitLibrary.Pull)
                } else {
                    // Warning: Delete project dir from workspace to avoid CWD error, then re-clone.
                    dir(env.WORKSPACE) {
                        // See Jenkins doc for deleteDir:
                        // https://www.jenkins.io/doc/pipeline/steps/workflow-basic-steps/#deletedir-recursively-delete-the-current-directory-from-the-workspace
                        deleteDir(env.PROJECT_DIR)
                        shellScriptHelper(GitLibrary.CloneRepository, [env.GIT_URL, env.PROJECT_DIR])
                    }
                }
            }
        } else {
            shellScriptHelper(GitLibrary.CloneRepository, [env.GIT_URL, env.PROJECT_DIR])
        }

        logger.stepsGroupEnd(stepsGroupName)

        stepsGroupName = 'Synchronize with Default Branch'
        logger.stepsGroupStart(stepsGroupName)

        dir(env.PROJECT_DIR) {
            String defaultBranch = shellScriptHelper(GitLibrary.GetOriginDefaultBranch)
            shellScriptHelper(GitLibrary.FetchOrigin)
            int defaultBranchExists = shellScriptHelper(GitLibrary.CheckOriginBranchExists, [defaultBranch])
            if (defaultBranchExists != 0) {
                logger.stepError("Branch ${defaultBranch} does not exist in the remote repository.")
            }

            int isRemoteBranchAncestorOfHead = shellScriptHelper(GitLibrary.CheckIsRemoteBranchAncestor, [defaultBranch])
            if (isRemoteBranchAncestorOfHead != 0) {
                logger.stepError("The ${env.GIT_BRANCH} branch is not up-to-date with the ${defaultBranch} branch.")
            }

            int mergeStatus = shellScriptHelper(GitLibrary.MergeOriginBranch, [defaultBranch])
            if (mergeStatus != 0) {
                logger.stepError("Failed to merge ${defaultBranch} into ${env.GIT_BRANCH}.")
            }

            String untrackedFiles = shellScriptHelper(GitLibrary.LfsListUntrackedFiles)
            if (!untrackedFiles.trim().isEmpty()) {
                shellScriptHelper(GitLibrary.LfsFetchAndCheckout)
            }
        }

        logger.stepsGroupEnd(stepsGroupName)

        if (env.PROJECT_TYPE == 'Unity_Project') {
            stepsGroupName = 'Get Unity Executable & Synchronize Unity and Rider IDE solution files'
            logger.stepsGroupStart(stepsGroupName)

            dir(env.PROJECT_DIR) {
                env.UNITY_EXECUTABLE = shellScriptHelper(ShellLibrary.GetUnityExecutable, [env.WORKSPACE, env.PROJECT_DIR])

                String stageName = 'Rider'
                String errorMassage = 'Synchronizing Unity and Rider IDE solution files failed'
                def unityUtil = load("${env.WORKSPACE}/groovy/unityHelper.groovy")
                unityUtil.runUnityStage(stageName, errorMassage)
            }

            logger.stepsGroupEnd(stepsGroupName)
        }

        logger.stageEnd(env.STAGE_NAME)
    }
}
