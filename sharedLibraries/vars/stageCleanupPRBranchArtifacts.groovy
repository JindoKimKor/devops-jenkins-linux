import utils.ShellLibrary
import utils.SSHShellLibrary

def call() {
    script {
        logger.stageStart(env.STAGE_NAME)

        logger.stepStart('Cleaning up Jenkins PR directory')
        String rootPath = env.WORKSPACE.replace(env.JOB_BASE_NAME, '')
        String foundPath = shellScriptHelper(ShellLibrary.FindPRJobDirectory, [rootPath, env.PR_BRANCH])
        String foundPathAtTmp = shellScriptHelper(ShellLibrary.FindPRJobDirectory, [rootPath, "${env.PR_BRANCH}@tmp"])
        if (foundPath) {
            logger.stepInfo("Found PRJob directory: ${foundPath}")
        } else {
            logger.stepInfo('PRJob directory not found')
        }
        if (foundPathAtTmp) {
            logger.stepInfo("Found PRJob @tmp directory: ${foundPathAtTmp}")
        } else {
            logger.stepInfo('PRJob @tmp directory not found')
        }

        if (foundPath) {
            echo 'PRJob directory exists. Deleting...'
            dir(foundPath) {
                deleteDir()
            }
        }
        if (foundPathAtTmp) {
            echo 'PRJob @tmp directory exists. Deleting...'
            dir(foundPathAtTmp) {
                deleteDir()
            }
        }

        logger.stepStart('Cleaning up dlx-webhost directory')
        try {
            String output = sh(
                script: """
                ssh -q -o BatchMode=yes -o ConnectTimeout=20 \\
                -i ${env.SSH_KEY} ${env.DLX_WEB_HOST_URL} exit 2>&1
                """,
                returnStdout: true,
                label: 'Check SSH connectivity'
            )
            logger.stepInfo("Output: ${output.stripIndent()}")
        } catch (Exception e) {
            logger.stepError("Failed to clean up dlx-webhost directory: ${e.message}", e)
        }

        shellScriptHelper(
            SSHShellLibrary.CleanMergedPRBranchFromHostServer,
            [env.FOLDER_NAME, env.TICKET_NUMBER, env.SSH_KEY, env.DLX_WEB_HOST_URL]
        )
        logger.stageEnd(env.STAGE_NAME)
    }
}
