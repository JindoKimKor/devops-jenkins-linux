import utils.ShellParams

def call() {
    script {
        echo '--------------------------------------------------------------------------------'
        echo "▶️ STAGE '${env.STAGE_NAME}' Starting"

        echo '📦 STEPS Initialize environment'
        env.FULL_COMMIT_HASH = ''
        // Extract ticket number from PR branch name (e.g., "ABC-123"), or set to empty string if not found
        echo "➡️ Extract ticket number from PR branch: ${PR_BRANCH}"
        env.TICKET_NUMBER = (PR_BRANCH.find(/[A-Za-z]+-[0-9]+/) ?: '')
        echo "➡️✅ Extract ticket number: ${env.TICKET_NUMBER}"

        // Get the first part of the job name before the first '/' as the folder name
        echo "➡️ Get folder name: ${JOB_NAME}"
        env.FOLDER_NAME = "${JOB_NAME}".split('/').first()
        echo "➡️✅ Get folder name: ${env.FOLDER_NAME}"

        ShellParams prBranchGitFetchParams = new ShellParams(
            script: "git fetch origin ${PR_BRANCH}",
            returnStatus: true,
            label: "[SHELL SCRIPT] Fetch Origin ${PR_BRANCH}"
        )

        ShellParams getLatestGitCommitHashParams = new ShellParams(
            script: "git rev-parse origin/${PR_BRANCH}",
            returnStdout: true,
            label: "[SHELL SCRIPT] Get Latest Git ${PR_BRANCH} Commit Hash"
        )

        // This python script is currently unused.
        // String pythonBitbucketCommitLookupCmd = "python '${WORKSPACE}/python/get_bitbucket_commit_hash.py' ${PR_COMMIT}"

        helperShellScript(prBranchGitFetchParams)
        env.FULL_COMMIT_HASH = helperShellScript(getLatestGitCommitHashParams)

        echo '📦✅ STEPS Initialize environment completed'

        echo "▶️✅ STAGE '${env.STAGE_NAME}' Completed"
        echo '--------------------------------------------------------------------------------'

        echo "${varsTest.toUpper('hello')}"
    }
}
