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
            """.stripIndent(),
            label: 'Clean merged PR branch from host server',
            returnStdout: true
        ]
    }

    static final Closure CreateDirectoryAndSetPermission = {
        String remoteProjectFolderName,
        String sshKey,
        String dlxWebHostUrl ->
        [
            script: """
            ssh -i ${sshKey} ${dlxWebHostUrl} sudo mkdir -p /var/www/html/${remoteProjectFolderName} && sudo chown vconadmin:vconadmin /var/www/html/${remoteProjectFolderName}
            """.stripIndent(),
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
            """.stripIndent(),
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
            """.stripIndent(),
            label: 'Update build URL',
            returnStatus: true
        ]
    }

    static final Closure CreateDirectoryAndSetPermissionForEconestogaDlxServer = {
        String remoteProjectFolderName,
        String sshKey,
        String dlxEconestogaUrl ->
        [
            script: """
            ssh -i ${sshKey} ${dlxEconestogaUrl} sudo mkdir -p /var/www/html/${remoteProjectFolderName} && sudo chown vconadmin:vconadmin /var/www/html/${remoteProjectFolderName}
            """.stripIndent(),
            label: 'Create directory and set permission for econestoga dlx server',
            returnStatus: true
        ]
    }

    static final Closure CopyBuildToEconestogaDlxServer = {
        String remoteProjectFolderName,
        String sshKey,
        String dlxEconestogaUrl,
        String projectDir ->
        [
            script: """
            scp -i ${sshKey} -rp ${projectDir}/Builds/* "\"${dlxEconestogaUrl}:/var/www/html/${remoteProjectFolderName}\""
            """.stripIndent(),
            label: 'Secured copy all WebGL components to the econestoga dlx server',
            returnStatus: true
        ]
    }

    static final Closure UpdateBuildURLForEconestogaDlxServer = {
        String remoteProjectFolderName,
        String sshKey,
        String dlxEconestogaUrl ->
        [
            script: """
            ssh -i ${sshKey} ${dlxEconestogaUrl} 'bash ~/ShellScripts/UpdateBuildURL.sh /var/www/html/${remoteProjectFolderName}'
            """.stripIndent(),
            label: 'Update build URL for econestoga dlx server by call shell script',
            returnStatus: true
        ]
    }

    static final Closure CheckSSHConnectivity = {
        String sshKey,
        String dlxWebHostUrl ->
        [
            script: """
            ssh -q \\
            -o BatchMode=yes \\
            -o ConnectTimeout=20 \\
            -o ConnectionAttempts=2 \\
            -i ${sshKey} ${dlxWebHostUrl} exit 2>&1
            """.stripIndent(),
            label: 'Check SSH connectivity',
            returnStdout: true
        ]
    }

}
