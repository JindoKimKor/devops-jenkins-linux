package utils

class SSHShellLibrary {

    static final Closure CleanMergedBranchFromWebServer = { String remoteProjectFolderName, String ticketNumber, String sshKey, String dlxWebHostUrl ->
        [
            script: """ssh -i ${sshKey} ${dlxWebHostUrl} \\
            \"rm -r -f /var/www/html/${remoteProjectFolderName}/PR-Builds/${ticketNumber}""",
            label: 'Clean merged branch from web server',
            returnStatus: true
        ]
    }

}
