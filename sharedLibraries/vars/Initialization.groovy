def call() {
    script {
        env.FULL_COMMIT_HASH = ''
        env.TICKET_NUMBER = ''
        env.FOLDER_NAME = ''

        Map shellPrBranchGitFetch = [
            script: "git fetch origin ${PR_BRANCH}",
            returnStatus: true,
            label: "[ShellScript] Fetch Origin ${PR_BRANCH}"
        ]

        Map shellGetLatestGitCommitHash = [
            script: "git rev-parse origin/${PR_BRANCH}",
            returnStdout: true,
            label: "[ShellScript] Get Latest Git ${PR_BRANCH} Commit Hash"
        ]

        // This python script is currently unused.
        // String pythonBitbucketCommitLookupCmd = "python '${WORKSPACE}/python/get_bitbucket_commit_hash.py' ${PR_COMMIT}"

        echo '--------------------------------------------------------------------------------'
        echo "▶️ Stage '${env.STAGE_NAME}' Starting"

        executeShellAndCheckStatus(shellPrBranchGitFetch)
        env.FULL_COMMIT_HASH = executeShellAndGetOutput(shellGetLatestGitCommitHash)

        echo "✨▶️ Stage '${env.STAGE_NAME}' Completed"
        echo '--------------------------------------------------------------------------------'
    }
}
