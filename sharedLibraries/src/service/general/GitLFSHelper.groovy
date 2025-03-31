package service.general

class GitLFSHelper {

    // Jenkins Script object
    def script

    // Constructor
    GitLFSHelper(script) {
        this.script = script
    }

    /**
     * Check for untracked LFS files and pull them if necessary.
     * To ensure that all LFS files, e.g. images and audios, are available in the pipeline
     */
    void checkAndPullUntrackedLFSFiles() {
        try {
            // Check for untracked LFS files
            String missingFiles = script.sh(script: "git lfs ls-files | awk '\$2 == \"-\" {print \$3}'", returnStdout: true).trim()

            // If there are untracked files, print them and run 'git lfs pull'
            if (missingFiles) {
                script.echo "Untracked large files detected: ${missingFiles}"
                script.echo "Running 'git lfs pull' to resolve..."
                script.sh 'git lfs pull'
            } else {
                script.echo 'No untracked large files found.'
            }
        } catch (Exception e) {
            script.echo "Failed to check for untracked LFS files: ${e.message}"
        }
    }

}
