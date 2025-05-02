import utils.ShellParams
import resource.Status

def call() {
    script {
        ShellParams envParams = new ShellParams(
            script: 'env',
            returnStdout: true,
            label: '[SHELL SCRIPT] Get Environment Variables'
        )

        shellScriptHelper(envParams)

        String stepsGroupName = ''

        logger.stageStart(env.STAGE_NAME)

        // === STEPS Group: Set Up Environment Variables ===
        stepsGroupName = 'Set Up Environment Variables'
        logger.stepsGroupStart(stepsGroupName)

        env.FULL_COMMIT_HASH = ''
        // Extract ticket number from PR branch name (e.g., "ABC-123"), or set to empty string if not found
        logger.stepStart("Extract ticket number from PR branch: ${GIT_BRANCH}")
        env.TICKET_NUMBER = (GIT_BRANCH.find(/[A-Za-z]+-[0-9]+/) ?: '')
        logger.stepSuccess("Extract ticket number: ${env.TICKET_NUMBER}")

        // Get the first part of the job name before the first '/' as the folder name
        logger.stepStart("Get folder name: ${JOB_NAME}")
        env.FOLDER_NAME = "${JOB_NAME}".split('/').first()
        logger.stepSuccess("Get folder name: ${env.FOLDER_NAME}")

        ShellParams prBranchGitFetchParams = new ShellParams(
            script: "git fetch origin ${GIT_BRANCH}",
            returnStatus: true,
            label: "[SHELL SCRIPT] Fetch Origin ${GIT_BRANCH}"
        )

        ShellParams getLatestGitCommitHashParams = new ShellParams(
            script: "git rev-parse origin/${GIT_BRANCH}",
            returnStdout: true,
            label: "[SHELL SCRIPT] Get Latest Git ${GIT_BRANCH} Commit Hash"
        )

        // This python script is currently unused.
        // String pythonBitbucketCommitLookupCmd = "python '${WORKSPACE}/python/get_bitbucket_commit_hash.py' ${PR_COMMIT}"

        shellScriptHelper(prBranchGitFetchParams)
        env.FULL_COMMIT_HASH = shellScriptHelper(getLatestGitCommitHashParams)

        echo "Full commit hash: ${env.FULL_COMMIT_HASH}, GIT_BRANCH: ${GIT_BRANCH}"
        logger.stepsGroupEnd(stepsGroupName)

        // === STEPS Group: Send Build Status to Bitbucket ===
        stepsGroupName = 'Send Build Status to Bitbucket'
        logger.stepsGroupStart(stepsGroupName)

        apiHelper.sendBuildStatusForCommit(Status.COMMIT_STATUS.INPROGRESS, "${env.TICKET_NUMBER}")

        logger.stepsGroupEnd(stepsGroupName)

        logger.stageEnd(env.STAGE_NAME)
    }
}
