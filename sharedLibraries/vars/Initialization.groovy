def call() {
    script {
        env.FULL_COMMIT_HASH = ''
        env.TICKET_NUMBER = ''
        env.FOLDER_NAME = ''

        Map shellPrBranchGitFetch = [
            script: "git fetch origin ${PR_BRANCH}",
            returnStatus: true,
            label: "[INFO] Fetch Origin ${PR_BRANCH}"
        ]

        Map shellGetLatestGitCommitHash = [
            script: "git rev-parse origin/${PR_BRANCH}",
            returnStdout: true,
            label: "[INFO] Get Latest Git ${PR_BRANCH} Commit Hash"
        ]

        // This python script is currently unused.
        // String pythonBitbucketCommitLookupCmd = "python '${WORKSPACE}/python/get_bitbucket_commit_hash.py' ${PR_COMMIT}"

        echo "▶️ Stage '${env.STAGE_NAME}' Starting ------------------------------------------------------------"

        int shellStatus = -1
        try {
            echo "➡️ Step 'Fetch Origin ${PR_BRANCH}' *****************"
            shellStatus = sh(shellPrBranchGitFetch)
        } catch (Exception e) {
            error "[FATAL] Exception occurred during fetch step execution for ${PR_BRANCH}: ${e.message}"
        }
        if (shellStatus == 0) {
            echo "✅ [INFO] ${PR_BRANCH} Fetch command successful."
        } else {
            error "❌ [FAIL] ${PR_BRANCH} Fetch command failed with status: ${shellStatus}. Label: ${shellPrBranchGitFetch.label}"
        }

        String shellOutput = null
        try {
            echo "➡️ Step 'Get Latest Git ${PR_BRANCH} Commit Hash' *****************"
            shellOutput = sh(shellGetLatestGitCommitHash).trim()
            env.FULL_COMMIT_HASH = shellOutput
        } catch (Exception e) {
            error "❌ [FATAL] Exception occurred during get latest commit hash step execution for ${PR_BRANCH}: ${e.message}"
        }

        if (shellOutput) {
            env.FULL_COMMIT_HASH = shellOutput
            echo "✅ [INFO] Successfully retrieved commit hash: ${env.FULL_COMMIT_HASH}"
        } else {
            echo "❌ [ERROR] Command succeeded but returned empty or null output. Label: ${shellGetLatestGitCommitHash.label}"
            error '❌[FATAL] Failed to retrieve a valid commit hash (empty output).'
        }
    }
}
