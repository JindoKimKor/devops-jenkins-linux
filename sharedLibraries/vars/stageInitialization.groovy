import utils.ShellParams

def call() {
    script {
        logger.stageStart(env.STAGE_NAME)

        // === STEPS Group: Set Up Environment Variables ===
        String groupName = 'Set Up Environment Variables'
        logger.stepsGroupStart(groupName)
        env.FULL_COMMIT_HASH = ''
        // Extract ticket number from PR branch name (e.g., "ABC-123"), or set to empty string if not found
        logger.stepStart("Extract ticket number from PR branch: ${PR_BRANCH}")
        env.TICKET_NUMBER = (PR_BRANCH.find(/[A-Za-z]+-[0-9]+/) ?: '')
        logger.stepSuccess("Extract ticket number: ${env.TICKET_NUMBER}")

        // Get the first part of the job name before the first '/' as the folder name
        logger.stepStart("Get folder name: ${JOB_NAME}")
        env.FOLDER_NAME = "${JOB_NAME}".split('/').first()
        logger.stepSuccess("Get folder name: ${env.FOLDER_NAME}")

        ShellParams prBranchGitFetchParams = new ShellParams(
            script: "git fetch origin ${PR_BRANCH}",
            returnStatus: true,
            label: "[SHELL SCRIPT] Fetch Origin ${PR_BRANCH}"
        )

        ShellParams getLatestGitCommitHashParams = new ShellParams(
            script: "git rev-parse origin/${PR_BRANCH}",
            returnStdout: true,
            label: "[SHELL SCRIPT] Get Latest Git ${PR_BRANCH} Commit Hash"
        )

        // This python script is currently unused.
        // String pythonBitbucketCommitLookupCmd = "python '${WORKSPACE}/python/get_bitbucket_commit_hash.py' ${PR_COMMIT}"

        shellScriptHelper(prBranchGitFetchParams)
        env.FULL_COMMIT_HASH = shellScriptHelper(getLatestGitCommitHashParams)

        logger.stepsGroupEnd(groupName)

        try {
            // Intentionally throw an exception to test error handling
            throw new Exception('Deliberately causing an exception')
        } catch (Exception e) {
            logger.stepError('Deliberately causing an exception Description', e)
        }

        logger.stageEnd(env.STAGE_NAME)
    }
}
