import utils.GitLibrary
import utils.ShellLibrary

def checkoutAndCleanProjectWorkspace() {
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
                    shellScriptHelper(GitLibrary.FetchBranch, [env.PR_BRANCH])
                    if (isGitIndexLockExists) {
                        shellScriptHelper(GitLibrary.RemoveIndexLock)
                    }
                    int branchExists = shellScriptHelper(GitLibrary.CheckBranchExists, [env.PR_BRANCH])
                    if (branchExists != 0) {
                        logger.stepError("Branch ${env.PR_BRANCH} does not exist in the remote repository.")
                    }
                    shellScriptHelper(GitLibrary.ResetHardHead)
                    shellScriptHelper(GitLibrary.CleanUntracked)
                    shellScriptHelper(GitLibrary.CheckoutBranch, [env.PR_BRANCH])
                    shellScriptHelper(GitLibrary.ResetHardOriginBranch, [env.PR_BRANCH])
                    shellScriptHelper(GitLibrary.ShowCurrentBranch)
                    shellScriptHelper(GitLibrary.Pull)
                } else {
                    // Warning: Delete project dir from workspace to avoid CWD error, then re-clone.
                    dir(env.WORKSPACE) {
                        // See Jenkins doc for deleteDir:
                        // https://www.jenkins.io/doc/pipeline/steps/workflow-basic-steps/#deletedir-recursively-delete-the-current-directory-from-the-workspace
                        dir(env.PROJECT_DIR) {
                            deleteDir()
                        }
                        shellScriptHelper(GitLibrary.CloneRepository, [env.REPO_SSH, env.PROJECT_DIR])
                    }
                }
        }
    } else {
        shellScriptHelper(GitLibrary.CloneRepository, [env.REPO_SSH, env.PROJECT_DIR])
    }
}

def synchronizeWithDefaultBranch() {
    dir(env.PROJECT_DIR) {
        String defaultBranch = shellScriptHelper(GitLibrary.GetOriginDefaultBranch)
        shellScriptHelper(GitLibrary.FetchOrigin)
        int defaultBranchExists = shellScriptHelper(GitLibrary.CheckOriginBranchExists, [defaultBranch])
        if (defaultBranchExists != 0) {
            logger.stepError("Branch ${defaultBranch} does not exist in the remote repository.")
        }

        int isRemoteBranchAncestorOfHead = shellScriptHelper(GitLibrary.CheckIsRemoteBranchAncestor, [defaultBranch])
        if (isRemoteBranchAncestorOfHead != 0) {
            logger.stepError("The ${env.PR_BRANCH} branch is not up-to-date with the ${defaultBranch} branch.")
        //TODO: Sending a message to Bitbucket about this issue.
        }

        int mergeStatus = shellScriptHelper(GitLibrary.MergeOriginBranch, [defaultBranch])
        if (mergeStatus != 0) {
            logger.stepError("Failed to merge ${defaultBranch} into ${env.PR_BRANCH}.")
        //TODO: Sending a message to Bitbucket about this issue.
        }
    }
}

def call() {
    script {
        String stepsGroupName = ''
        logger.stageStart(env.STAGE_NAME)

        stepsGroupName = 'Checkout & Clean Project Workspace'
        logger.stepsGroupStart(stepsGroupName)

        checkoutAndCleanProjectWorkspace()

        logger.stepsGroupEnd(stepsGroupName)

        stepsGroupName = 'Synchronize with Default Branch'
        logger.stepsGroupStart(stepsGroupName)

        if (env.PR_STATE != 'MERGED') {
            synchronizeWithDefaultBranch()
        }

        logger.stepsGroupEnd(stepsGroupName)

        String untrackedFiles = shellScriptHelper(GitLibrary.LfsListUntrackedFiles)
        if (!untrackedFiles.trim().isEmpty()) {
            shellScriptHelper(GitLibrary.LfsFetchAndCheckout)
        }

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
