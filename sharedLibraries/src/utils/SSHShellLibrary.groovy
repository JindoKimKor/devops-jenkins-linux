package utils

class SSHShellLibrary {

    static final Closure CleanMergedPRBranchFromHostServer = {
        String remoteProjectFolderName,
        String ticketNumber,
        String sshKey,
        String dlxWebHostUrl ->
        [
            script: """
            ssh -i ${sshKey} ${dlxWebHostUrl} rm -r -f /var/www/html/${remoteProjectFolderName}/PR-Builds/${ticketNumber}
            """,
            label: 'Clean merged PR branch from host server',
            returnStatus: true
        ]
    }

    static final Closure CreateDirectoryAndSetPermission = {
        String remoteProjectFolderName,
        String sshKey,
        String dlxWebHostUrl ->
        [
            script: """
            ssh -i ${sshKey} ${dlxWebHostUrl} sudo mkdir -p /var/www/html/${remoteProjectFolderName} && sudo chown vconadmin:vconadmin /var/www/html/${remoteProjectFolderName}
            """,
            label: 'Create directory and set permission',
            returnStatus: true
        ]
    }

    static final Closure CopyBuildToHostServer = {
        String remoteProjectFolderName,
        String sshKey,
        String dlxWebHostUrl,
        String projectDir ->
        [
            script: """
            scp -i ${sshKey} -rp ${projectDir}/Builds/* \"${dlxWebHostUrl}:/var/www/html/${remoteProjectFolderName}\"
            """,
            label: 'Copy build to host server',
            returnStatus: true
        ]
    }

    static final Closure UpdateBuildURL = {
        String remoteProjectFolderName,
        String sshKey,
        String dlxWebHostUrl ->
        [
            script: """
            ssh -i ${sshKey} ${dlxWebHostUrl} 'bash ~/ShellScripts/UpdateBuildURL.sh /var/www/html/${remoteProjectFolderName}'
            """,
            label: 'Update build URL',
            returnStatus: true
        ]
    }
}
