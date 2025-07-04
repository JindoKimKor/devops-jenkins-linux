import resource.Status
import utils.GitLibrary
import utils.ShellLibrary

def assignReportPath() {
    try {
        logger.stepStart('Configure Report Directory Environment Variable')
        if (env.PROJECT_TYPE == 'Unity_Project') {
            env.REPORT_DIR =
                (env.PR_STATE == 'MERGED') ?
                "${env.WORKSPACE}/DeploymentJob/${env.PR_BRANCH}" :
                "${env.WORKSPACE}/PRJob/${env.PR_BRANCH}"
        } else if (env.PROJECT_TYPE == 'Jenkins_Project') {
            env.REPORT_DIR = "${env.WORKSPACE}/docs"
        } else if (env.PROJECT_TYPE == 'JS_Project') {
            env.REPORT_DIR = "${env.WORKSPACE}/PRJob/${env.PR_BRANCH}/Build_${BUILD_NUMBER}"
        }
        logger.stepSuccess("REPORT_DIR: ${env.REPORT_DIR}")
    } catch (Exception e) {
        logger.stepError("Failed to configure Report Directory Environment Variable: ${e.message}", e)
    }
}

def call() {
    script {
        shellScriptHelper(ShellLibrary.PrintJenkinsEnv)

        logger.stepInfo("FULL_REQUEST_BODY: ${env.FULL_REQUEST_BODY}")

        logger.stageStart(env.STAGE_NAME)

        // === STEPS Group: Set Up Environment Variables ===
        logger.stepsGroupStart('Set Up Environment Variables')

        logger.stepInfo("X-Event-Key: ${env.x_event_key}")

        // Set up environment variables for repo:push event trigger
        if (env.x_event_key == 'repo:push') {
            logger.stepStart('Configure Jenkins environment variables for repo:push event trigger')

            env.PR_BRANCH = env.FULL_REQUEST_BODY_push_changes_0_new_name
            logger.stepInfo("PR_BRANCH: ${env.PR_BRANCH}")

            env.PR_COMMIT = env.FULL_REQUEST_BODY_push_changes_0_new_target_hash
            logger.stepInfo("PR_COMMIT: ${env.PR_COMMIT}")

            if (env.PR_STATE != 'MERGED') {
                env.PR_STATE = 'OPEN'
            }
            logger.stepInfo("PR_STATE: ${env.PR_STATE}")
        }

        if (!env.PR_BRANCH || env.PR_BRANCH == 'main') {
            error("❌ PR_BRANCH is '${env.PR_BRANCH}', pipeline is not allowed to proceed.")
        }

        // Set up environment variables for report path
        assignReportPath()

        // Set up environment variables for destination(default) branch
        dir(env.PROJECT_DIR) {
            String defaultBranch = shellScriptHelper(
                GitLibrary.GetOriginDefaultBranch)
            env.DESTINATION_BRANCH = defaultBranch
        }
        logger.stepInfo("DESTINATION_BRANCH: ${env.DESTINATION_BRANCH}")

        // Extract ticket number from PR branch name (e.g., "ABC-123"), or set to empty string if not found
        logger.stepStart("Extract ticket number from PR branch: ${env.PR_BRANCH}")
        env.TICKET_NUMBER = (env.PR_BRANCH.find(/[A-Za-z]+-[0-9]+/) ?: '')
        logger.stepInfo("Extract ticket number: ${env.TICKET_NUMBER}")

        // Get the first part of the job name before the first '/' as the folder name
        logger.stepStart("Get folder name: ${env.JOB_NAME}")
        env.FOLDER_NAME = "${env.JOB_NAME}".split('/').first()
        logger.stepInfo("Get folder name: ${env.FOLDER_NAME}")

        dir(env.PROJECT_DIR) {
            int fetchOriginExitCode = shellScriptHelper(GitLibrary.FetchOriginReturnStatus)
            if (fetchOriginExitCode != 0) {
                String fetchOriginStdout = shellScriptHelper(GitLibrary.FetchOriginReturnStdout)
                logger.stepError("Failed to fetch origin: \n${fetchOriginStdout}")
            }
        }

        logger.stepsGroupEnd('Set Up Environment Variables')

        // === STEPS Group: Send Build Status to Bitbucket ===
        logger.stepsGroupStart('Send Build Status to Bitbucket')

        def bitbucketApiHelperResponse = bitbucketApiHelper(
            bitbucketApiLibrary.createBuildStatusForCommit(
                Status.COMMIT_STATUS.INPROGRESS,
                '🏃 In Progress'
            )
        )
        logger.stepInfo("Bitbucket API Helper Response: \n${bitbucketApiHelperResponse}")

        logger.stepsGroupEnd('Send Build Status to Bitbucket')

        logger.stageEnd(env.STAGE_NAME)
    }
}
