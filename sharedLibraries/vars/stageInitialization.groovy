import resource.Status
import utils.GitLibrary
import utils.ShellLibrary

def call() {
    script {
        logger.stepWarning(
            '''
            If WebGL build has a lighting issue, please check these files:
            1. Lighting file:
            2. Reflection probe file:
            '''
        ).stripIndent()

        String stepsGroupName = ''

        shellScriptHelper(ShellLibrary.PrintJenkinsEnv)

        logger.stageStart(env.STAGE_NAME)

        // === STEPS Group: Set Up Environment Variables ===
        stepsGroupName = 'Set Up Environment Variables'
        logger.stepsGroupStart(stepsGroupName)

        logger.stepInfo("X-Event-Key: ${env.x_event_key}")
        if (env.x_event_key == 'repo:push') {
            env.PR_BRANCH = env.FULL_REQUEST_BODY_push_changes_0_new_name
            logger.stepInfo("PR_BRANCH: ${env.PR_BRANCH}")
            env.PR_COMMIT = env.FULL_REQUEST_BODY_push_changes_0_new_target_hash
            logger.stepInfo("PR_COMMIT: ${env.PR_COMMIT}")
            if (env.PR_STATE != 'MERGED') {
                env.PR_STATE = 'OPEN'
            }
        }
        if (env.PROJECT_TYPE == 'Unity_Project') {
            env.REPORT_DIR = "${env.WORKSPACE}/PRJob/${env.PR_BRANCH}"
        } else if (env.PROJECT_TYPE == 'Jenkins_Project') {
            env.REPORT_DIR = "${env.WORKSPACE}/docs"
        } else if (env.PROJECT_TYPE == 'JS_Project') {
            env.REPORT_DIR = "${env.WORKSPACE}/PRJob/${env.PR_BRANCH}/Build_${BUILD_NUMBER}"
        }

        dir(env.PROJECT_DIR) {
            String defaultBranch = shellScriptHelper(GitLibrary.GetOriginDefaultBranch)
            env.DESTINATION_BRANCH = defaultBranch
            logger.stepInfo("Default branch: ${defaultBranch}")
        }
        logger.stepInfo("DESTINATION_BRANCH: ${env.DESTINATION_BRANCH}")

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
