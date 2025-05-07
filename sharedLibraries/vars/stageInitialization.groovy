import resource.Status
import utils.GitLibrary
import utils.ShellLibrary

def call() {
    script {
        String stepsGroupName = ''

        shellScriptHelper(ShellLibrary.PrintJenkinsEnv)

        logger.stepInfo("FULL_REQUEST_BODY: ${env.FULL_REQUEST_BODY}")

        logger.stepInfo("X-Event-Key: ${env.x_event_key}")

        logger.stageStart(env.STAGE_NAME)

        // === STEPS Group: Set Up Environment Variables ===
        stepsGroupName = 'Set Up Environment Variables'
        logger.stepsGroupStart(stepsGroupName)

        if (env.x_event_key == 'repo:push') {
            logger.stepInfo("PR_BRANCH: ${env.FULL_REQUEST_BODY_push_changes_0_new_name}")
            // env.PR_BRANCH = env.FULL_REQUEST_BODY_push_changes_0_new_name

            def parseJson = readJSON text: env.FULL_REQUEST_BODY
            env.PR_BRANCH = parseJson.push_changes[0].new_name
            env.PR_COMMIT = parseJson.push_changes[0].new_target_hash
            logger.stepInfo("PR_BRANCH: ${env.PR_BRANCH}")
            logger.stepInfo("PR_COMMIT: ${env.PR_COMMIT}")
        }

        // Extract ticket number from PR branch name (e.g., "ABC-123"), or set to empty string if not found
        logger.stepStart("Extract ticket number from PR branch: ${env.PR_BRANCH}")
        env.TICKET_NUMBER = (env.PR_BRANCH.find(/[A-Za-z]+-[0-9]+/) ?: '')
        logger.stepSuccess("Extract ticket number: ${env.TICKET_NUMBER}")

        // Get the first part of the job name before the first '/' as the folder name
        logger.stepStart("Get folder name: ${env.JOB_NAME}")
        env.FOLDER_NAME = "${env.JOB_NAME}".split('/').first()
        logger.stepSuccess("Get folder name: ${env.FOLDER_NAME}")

        shellScriptHelper(GitLibrary.FetchOrigin)

        logger.stepsGroupEnd(stepsGroupName)

        // === STEPS Group: Send Build Status to Bitbucket ===
        stepsGroupName = 'Send Build Status to Bitbucket'
        logger.stepsGroupStart(stepsGroupName)

        try {
            bitbucketApiHelper(
                bitbucketApiLibrary.createBuildStatusForCommit(Status.COMMIT_STATUS.INPROGRESS, '🏃 In Progress')
            )
        } catch (Exception e) {
            logger.stepError('Exception occurred during API request', e)
        }

        logger.stepsGroupEnd(stepsGroupName)

        logger.stageEnd(env.STAGE_NAME)
    }
}
