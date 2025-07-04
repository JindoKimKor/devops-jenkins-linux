import utils.GitLibrary
import utils.ShellLibrary

def runUnityPrepStage() {
    logger.stepsGroupStart('Get Unity Executable & Synchronize Unity and Rider IDE solution files')
    dir(env.PROJECT_DIR) {
        env.UNITY_EXECUTABLE = shellScriptHelper(ShellLibrary.GetUnityExecutable, [env.WORKSPACE, env.PROJECT_DIR])
        def unityUtil = load("${env.WORKSPACE}/groovy/unityHelper.groovy")
        unityUtil.runUnityStage('Rider', 'Synchronizing Unity and Rider IDE solution files failed')
    }
    logger.stepsGroupEnd('Get Unity Executable & Synchronize Unity and Rider IDE solution files')
}

def cloneProject() {
    logger.stepStart("Clone Git repository from ${env.REPO_SSH} into ${env.PROJECT_DIR}")
    dir(env.WORKSPACE) {
        shellScriptHelper(GitLibrary.CloneRepository, [env.REPO_SSH, env.PROJECT_DIR])
    }
}

def deleteAndRecloneProject() {
    logger.stepStart('Delete and re-clone due to missing .git directory')
    dir(env.WORKSPACE) {
        dir(env.PROJECT_DIR) {
            // Jenkins doc for deleteDir:
            // https://www.jenkins.io/doc/pipeline/steps/workflow-basic-steps/#deletedir-recursively-delete-the-current-directory-from-the-workspace
            deleteDir()
        }
        shellScriptHelper(GitLibrary.CloneRepository, [env.REPO_SSH, env.PROJECT_DIR])
    }
}

def cleanIfDirty() {
    dir(env.PROJECT_DIR) {
        String statusPorcelainOutput = shellScriptHelper(GitLibrary.StatusPorcelain).trim()

        if (statusPorcelainOutput == '') {
            logger.stepInfo('Working directory and index are clean.')
        } else if (statusPorcelainOutput.startsWith('fatal:')) {
            logger.stepError("${statusPorcelainOutput}")
        } else {
            logger.stepInfo("Working directory and index changes detected.\n${statusPorcelainOutput}")

            boolean isUntrackedFiles = false
            boolean isIgnoredFiles = false
            boolean isUncommittedChanges = false

            statusPorcelainOutput.split('\n').each { line ->
                String trimmedLine = line.trim()
                if (trimmedLine.startsWith('M') || trimmedLine.startsWith('A') || trimmedLine.startsWith('D')) {
                    isUncommittedChanges = true
                } else if (trimmedLine.startsWith('??')) {
                    isUntrackedFiles = true
                } else if (trimmedLine.startsWith('!!')) {
                    isIgnoredFiles = true
                }
            }

            if (isUncommittedChanges) {
                logger.stepInfo('Working directory and index changes detected.')
                shellScriptHelper(GitLibrary.ResetHard)
            }

            if (isUntrackedFiles) {
                logger.stepInfo('Untracked files detected.')
                shellScriptHelper(GitLibrary.CleanUntracked)
            }

            if (isIgnoredFiles) {
                logger.stepAttention('Ignored files detected.')
            }
        }
    }
}

def prepareExistingGitProject(boolean isGitIndexLockExists, String targetBranch) {
    logger.stepsGroupStart('Checkout & Clean Project Workspace')
    dir(env.PROJECT_DIR) {
        if (isGitIndexLockExists) {
            shellScriptHelper(GitLibrary.RemoveIndexLock)
        }

        String currentBranch = shellScriptHelper(GitLibrary.ShowCurrentBranch).trim()
        if (currentBranch.startsWith('fatal:')) {
            logger.stepError("${currentBranch}")
        } else if (currentBranch == '') {
            logger.stepWarning('Detached HEAD: no branch name returned.')
        }

        cleanIfDirty()
        shellScriptHelper(GitLibrary.CheckoutBranch, [targetBranch])

        if (targetBranch != currentBranch) {
            logger.stepAttention("Branch changed from ${currentBranch} → ${targetBranch}, cleaning workspace again.")
            cleanIfDirty()
        }

        int fetchStatus = shellScriptHelper(GitLibrary.FetchOriginBranchReturnStatus, [targetBranch])
        if (fetchStatus != 0) {
            String error = shellScriptHelper(GitLibrary.FetchOriginBranchReturnStdout, [targetBranch])
            logger.stepError("Failed to fetch ${targetBranch}:\n${error}")
        } else {
            shellScriptHelper(GitLibrary.ResetHardOriginBranch, [targetBranch])
            shellScriptHelper(GitLibrary.Pull)
        }
    }
    logger.stepsGroupEnd('Checkout & Clean Project Workspace')
}

def synchronizeWithDefaultBranch() {
    logger.stepsGroupStart('Synchronize with Default Branch')
    dir(env.PROJECT_DIR) {
        String defaultBranch = shellScriptHelper(GitLibrary.GetOriginDefaultBranch)
        int defaultBranchExists = shellScriptHelper(GitLibrary.CheckOriginBranchExists, [defaultBranch])
        if (defaultBranchExists != 0) {
            logger.stepError("Branch ${defaultBranch} does not exist in the remote repository.")
        }

        int isRemoteBranchAncestorOfHead = shellScriptHelper(GitLibrary.CheckIsRemoteBranchAncestor, [defaultBranch])
        if (isRemoteBranchAncestorOfHead != 0) {
            logger.stepWarning("The ${env.PR_BRANCH} branch is not up-to-date with the ${defaultBranch} branch.")
        //TODO: Sending a message to Bitbucket about this issue.
        }

        int mergeStatus = shellScriptHelper(GitLibrary.MergeOriginBranch, [defaultBranch])
        if (mergeStatus != 0) {
            logger.stepError("Failed to merge ${defaultBranch} into ${env.PR_BRANCH}.")
        //TODO: Sending a message to Bitbucket about this issue.
        }
    }
    logger.stepsGroupEnd('Synchronize with Default Branch')
}

def call() {
    script {
        logger.stageStart(env.STAGE_NAME)

        logger.stepsGroupStart('Validate Project Workspace')
        boolean isProjectDirectoryExists = fileExists(env.PROJECT_DIR)
        if (!isProjectDirectoryExists) {
            logger.stepAttention("Project directory does not exist: ${env.PROJECT_DIR}")
        }
        boolean hasGitDirectory = fileExists("${env.PROJECT_DIR}/.git")
        if (!hasGitDirectory) {
            logger.stepAttention("Git directory does not exist: ${env.PROJECT_DIR}/.git")
        }
        boolean isGitIndexLockExists = fileExists("${env.PROJECT_DIR}/.git/index.lock")
        if (isGitIndexLockExists) {
            logger.stepAttention("Git index lock file exists: ${env.PROJECT_DIR}/.git/index.lock")
        }
        String targetBranch = (env.PR_STATE == 'MERGED') ? env.DESTINATION_BRANCH : env.PR_BRANCH

        logger.stepsGroupEnd('Validate Project Workspace')

        if (isProjectDirectoryExists == false) {
            cloneProject()
        } else if (isProjectDirectoryExists == true && hasGitDirectory == false) {
            deleteAndRecloneProject()
        } else if (isProjectDirectoryExists == true && hasGitDirectory == true) {
            prepareExistingGitProject(isGitIndexLockExists, targetBranch)
        } else {
            logger.stepError("Unexpected state: Project directory exists: ${isProjectDirectoryExists}, Git directory exists: ${hasGitDirectory}")
        }

        if (env.PR_STATE != 'MERGED') {
            synchronizeWithDefaultBranch()
        }

        dir(env.PROJECT_DIR) {
            String missingFiles = shellScriptHelper(GitLibrary.LfsFilesMissingFromGitIndex)
            if (!missingFiles.trim().isEmpty()) {
                int lfsFetchAndCheckoutStatus = shellScriptHelper(GitLibrary.LfsFetchAndCheckout)
                if (lfsFetchAndCheckoutStatus != 0) {
                    logger.stepError('LFS fetch/checkout may have failed')
            } else {
                    logger.stepInfo('LFS fetch/checkout completed successfully')
                }
            }
        }
        if (env.PROJECT_TYPE == 'Unity_Project') {
            runUnityPrepStage()
        }

        logger.stageEnd(env.STAGE_NAME)
    }
}
