package service.general

class PrepareWorkspaceService {

    // Jenkins Script object
    def jenkinsfile

    /**
     * Inject Jenkinsfile object
     */
    PrepareWorkspaceService(jenkinsfile) {
        this.jenkinsfile = jenkinsfile
    }

    /**
     * Check for untracked LFS files and pull them if necessary.
     */
    void checkAndPullUntrackedLFSFiles() {
        try {
            // Check for untracked LFS files
            String untrackedLfsFiles = jenkinsfile.sh(script: "git lfs ls-files | awk '\$2 == \"-\" {print \$3}'", returnStdout: true).trim()

            // If there are untracked files, print them and run 'git lfs pull'
            if (untrackedLfsFiles) {
                jenkinsfile.echo "Untracked large files detected: ${untrackedLfsFiles}"
                jenkinsfile.echo "Running 'git lfs pull' to resolve..."
                jenkinsfile.sh(script: 'git lfs pull', returnStdout: true)
            } else {
                jenkinsfile.echo 'No untracked large files found.'
            }
        } catch (Exception e) {
            jenkinsfile.echo "Failed to check for untracked LFS files: ${e.message}"
        }
    }
}