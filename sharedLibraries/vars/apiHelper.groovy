import resource.Status

/**
 * Creates a new build status against the specified commit.
 * If the specified key already exists, the existing status object will be overwritten.
 * https://developer.atlassian.com/cloud/bitbucket/rest/api-group-commit-statuses/#api-repositories-workspace-repo-slug-commit-commit-statuses-build-post
 * @param status The status to send.
 */
def sendBuildStatus(String status) {
    // 1. Configure environment variables
    String jobRepo = env.JOB_REPO
    String prCommit = env.PR_COMMIT
    String buildId = env.BUILD_ID
    String buildUrl = env.BUILD_URL
    // To associate a commit status to a pull request, the refname field must be set to the source branch of the pull request.
    String prBranch = env.PR_BRANCH
    String credentialId = 'bitbucket-access-token'

    // 2 Validate Environment Variables
    if (!jobRepo || !prCommit || !buildId || !buildUrl || !prBranch) {
        logger.stepError("Missing required environment variables: JOB_REPO, PR_COMMIT, BUILD_ID, BUILD_URL, PR_BRANCH")
    }

    String url = "${jobRepo}/commit/${prCommit}/statuses/build"


    String response = sh(script: "curl -X POST -H \"Authorization: Bearer ${bitbucketAccessToken}\" -H \"Content-Type: application/json\" -d \"${buildStatus}\" ${url}", returnStdout: true)
    return response
}
