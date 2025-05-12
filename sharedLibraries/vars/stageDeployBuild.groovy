import utils.SSHShellLibrary

def call() {
    script {
        logger.stageStart(env.STAGE_NAME)

        logger.stepsGroupStart('Deploy Build to DLX Webhost')
        try {
            String output = shellScriptHelper(
                SSHShellLibrary.CheckSSHConnectivity,
                [env.SSH_KEY, env.DLX_WEB_HOST_URL]
            )
            if (output == '') {
                logger.stepInfo('SSH connectivity check passed')
            }
        } catch (Exception e) {
            logger.stepError("Failed to connect to dlx-webhost server: ${e.message}", e)
        }

        shellScriptHelper(
            SSHShellLibrary.CreateDirectoryAndSetPermission,
            [env.FOLDER_NAME, env.SSH_KEY, env.DLX_WEB_HOST_URL]
        )

        shellScriptHelper(
            SSHShellLibrary.CopyBuildToHostServer,
            [env.FOLDER_NAME, env.SSH_KEY, env.DLX_WEB_HOST_URL, env.PROJECT_DIR]
        )
        //call script to copy that into the deployed server
        shellScriptHelper(
            SSHShellLibrary.UpdateBuildURL,
            [env.FOLDER_NAME, env.SSH_KEY, env.DLX_WEB_HOST_URL]
        )

        logger.stepsGroupEnd('Deploy Build to DLX Webhost')

        //if (DLX_PROJECT_LIST.contains(PR_REPO_NAME)) {
            logger.stepsGroupStart('Deploy Build to DLX Econestoga Server')
            echo "List of DLX Repositories: ${DLX_PROJECT_LIST}"

            try {
                String output = shellScriptHelper(
                    SSHShellLibrary.CheckSSHConnectivity,
                    [env.SSH_KEY, env.DLX_ECONESTOGA_URL]
                )
                if (output == '') {
                    logger.stepInfo('SSH connectivity check passed')
                }
            } catch (Exception e) {
                logger.stepError("Failed to connect to dlx-econestoga server: ${e.message}", e)
            }

            shellScriptHelper(
                SSHShellLibrary.CreateDirectoryAndSetPermissionForEconestogaDlxServer,
                [env.FOLDER_NAME, env.SSH_KEY, env.DLX_ECONESTOGA_URL]
            )

            shellScriptHelper(
                SSHShellLibrary.CopyBuildToEconestogaDlxServer,
                [env.FOLDER_NAME, env.SSH_KEY, env.DLX_ECONESTOGA_URL, env.PROJECT_DIR]
            )

            shellScriptHelper(
                SSHShellLibrary.UpdateBuildURLForEconestogaDlxServer,
                [env.FOLDER_NAME, env.SSH_KEY, env.DLX_ECONESTOGA_URL]
            )
            logger.stepsGroupEnd('Deploy Build to DLX Econestoga Server')
        //}

        logger.stageEnd(env.STAGE_NAME)
    }
}
