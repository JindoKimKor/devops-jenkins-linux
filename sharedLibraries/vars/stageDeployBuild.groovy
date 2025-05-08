def call() {
    script {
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

        if (DLX_PROJECT_LIST.contains(PR_REPO_NAME)) {
            echo 'Deploying build to eConestoga dlx web server...'
            echo "List of DLX Repositories: ${DLX_PROJECT_LIST}"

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
        }
    }
}
