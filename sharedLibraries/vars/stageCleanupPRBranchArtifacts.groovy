import utils.ShellLibrary
import utils.SSHShellLibrary

def call() {
    script {
        logger.stageStart(env.STAGE_NAME)

        logger.stepStart('Cleaning up Jenkins PR directory')
        String rootPath = env.WORKSPACE.replace(env.JOB_BASE_NAME, '')
        String foundPath = shellScriptHelper(ShellLibrary.FindPRJobDirectory, [rootPath, PR_BRANCH])
        if (foundPath) {
            logger.stepInfo("Found PRJob directory: ${foundPath}")
        } else {
            logger.stepInfo('PRJob directory not found')
        }
        boolean prJobExists = fileExists(foundPath)
        logger.stepInfo("PRJob directory exists: ${prJobExists}")
        boolean prJobExistsAtTmp = fileExists("${foundPath}@tmp")
        logger.stepInfo("PRJob @tmp directory exists: ${prJobExistsAtTmp}")

        if (prJobExists) {
            echo 'PRJob directory exists. Deleting...'
            dir(foundPath) {
                deleteDir()
            }
        }
        if (prJobExistsAtTmp) {
            echo 'PRJob @tmp directory exists. Deleting...'
            dir("${foundPath}@tmp") {
                deleteDir()
            }
        }

        logger.stepStart('Cleaning up dlx-webhost directory')
        shellScriptHelper(
            SSHShellLibrary.CleanMergedBranchFromWebServer,
            [env.FOLDER_NAME, env.TICKET_NUMBER, env.SSH_KEY, env.DLX_WEB_HOST_URL]
        )
        logger.stageEnd(env.STAGE_NAME)
    }
}
