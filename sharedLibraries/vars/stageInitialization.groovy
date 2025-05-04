import resource.Status
import utils.BitbucketApiLibrary
import utils.GitLibrary
import utils.ShellLibrary

def call() {
    script {
        String stepsGroupName = ''

        logger.stageStart(env.STAGE_NAME)

        shellScriptHelper(ShellLibrary.PRINT_JENKINS_ENV)

        // === STEPS Group: Set Up Environment Variables ===
        stepsGroupName = 'Set Up Environment Variables'
        logger.stepsGroupStart(stepsGroupName)

        // Extract ticket number from PR branch name (e.g., "ABC-123"), or set to empty string if not found
        logger.stepStart("Extract ticket number from PR branch: ${env.GIT_BRANCH}")
        env.TICKET_NUMBER = (env.GIT_BRANCH.find(/[A-Za-z]+-[0-9]+/) ?: '')
        logger.stepSuccess("Extract ticket number: ${env.TICKET_NUMBER}")

        // Get the first part of the job name before the first '/' as the folder name
        logger.stepStart("Get folder name: ${env.JOB_NAME}")
        env.FOLDER_NAME = "${env.JOB_NAME}".split('/').first()
        logger.stepSuccess("Get folder name: ${env.FOLDER_NAME}")

        shellScriptHelper(GitLibrary.FETCH_ORIGIN)

        logger.stepsGroupEnd(stepsGroupName)

        // === STEPS Group: Send Build Status to Bitbucket ===
        stepsGroupName = 'Send Build Status to Bitbucket'
        logger.stepsGroupStart(stepsGroupName)

        BitbucketApiLibrary bitbucketApiLibrary = new BitbucketApiLibrary(this)

        bitbucketApiHelper(
            bitbucketApiLibrary.createBuildStatusForCommit,
            [
                Status.COMMIT_STATUS.INPROGRESS,
                '🏃 In Progress'
            ]
        )

        logger.stepsGroupEnd(stepsGroupName)

        logger.stageEnd(env.STAGE_NAME)
    }
}
