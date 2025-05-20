import utils.ShellLibrary
import utils.SSHShellLibrary

def call() {
    script {
        logger.stageStart(env.STAGE_NAME)

        logger.stepsGroupStart('Cleanup PR Branch Reports & Artifacts')
        String rootPath = env.WORKSPACE.replace(env.JOB_BASE_NAME, '')

        String foundPath = shellScriptHelper(ShellLibrary.FindPRJobDirectory, [rootPath, env.PR_BRANCH])
        if (foundPath) {
            logger.stepInfo("Found PRJob directory: ${foundPath}")
        } else {
            logger.stepAttention('PRJob directory not found')
        }

        String foundPathAtTmp = shellScriptHelper(ShellLibrary.FindPRJobDirectory, [rootPath, "${env.PR_BRANCH}@tmp"])
        if (foundPathAtTmp) {
            logger.stepInfo("Found PRJob @tmp directory: ${foundPathAtTmp}")
        } else {
            logger.stepAttention('PRJob @tmp directory not found')
        }

        if (foundPath) {
            logger.stepStart('PRJob directory exists. Deleting...')
            dir(foundPath) {
                deleteDir()
            }
        }
        if (foundPathAtTmp) {
            logger.stepStart('PRJob @tmp directory exists. Deleting...')
            dir(foundPathAtTmp) {
                deleteDir()
            }
        }

        logger.stepsGroupEnd('Cleanup PR Branch Reports & Artifacts')

        logger.stepsGroupStart('Clean PR Branch Build and Reports on Remote Host')
        try {
            String output = shellScriptHelper(
                SSHShellLibrary.CheckSSHConnectivity,
                [env.SSH_KEY, env.DLX_WEB_HOST_URL]
            )
            if (output == '') {
                logger.stepSuccess('SSH connectivity check passed')
            }
        } catch (Exception e) {
            logger.stepError("Failed to connect to dlx-webhost server: ${e.message}", e)
        }

        shellScriptHelper(
            SSHShellLibrary.CleanMergedPRBranchFromHostServer,
            [env.FOLDER_NAME, env.TICKET_NUMBER, env.SSH_KEY, env.DLX_WEB_HOST_URL]
        )

        logger.stepsGroupEnd('Clean PR Branch Build and Reports on Remote Host')

        logger.stageEnd(env.STAGE_NAME)
    }
}
