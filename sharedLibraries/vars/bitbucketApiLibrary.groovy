import resource.Status
import groovy.json.JsonOutput

/**
 * Creates a build status against the specified commit.
 * @param status Build status (resource.Status.COMMIT_STATUS enum value)
 * @param description Build status description
 * @return Map [apiUrl: String, requestBody: String, method: String] or null on error
 * API Document: https://developer.atlassian.com/cloud/bitbucket/rest/api-group-commit-statuses/#api-repositories-workspace-repo-slug-commit-commit-statuses-build-post
 */
def createBuildStatusForCommit(String status, String description = '') {
    final String className = this.class.simpleName
    final String buildUrlPipelineGraphSuffix = 'pipeline-graph/'
    final String method = 'POST'

    logger.stepStart("[${className}]: Starting createBuildStatusForCommit execution")
    if (!(status in Status.COMMIT_STATUS.values())) {
        logger.stepError("[${className}]: Invalid status: ${status}",
            new IllegalArgumentException("[${className}]: Invalid status: ${status}"))
    }

    String jobRepo = ''
    String prCommit = ''
    String key = ''
    String buildPipelineGraphUrl = ''
    String prBranch = ''
    String apiUrlString = ''
    String requestBody = ''

    try {
        // 1. Configure request variables
        jobRepo = env.JOB_REPO
        prCommit = env.PR_COMMIT
        key = env.PR_STATE == 'MERGED' ?
            env.BUILD_ID + '-Merge-Request' :
            env.BUILD_ID + '-Pull-Request'
        buildPipelineGraphUrl = env.BUILD_URL + buildUrlPipelineGraphSuffix
        prBranch = env.PR_BRANCH
        apiUrlString = ''
        requestBody = ''
    } catch (Exception e) {
        logger.stepError("[${className}]: Exception occurred during API request", e)
    }

    // 1.1. Configure API URL
    apiUrlString = "${jobRepo}/commit/${prCommit}/statuses/build"

    // 2. Validate request variables
    if (!jobRepo || !prCommit || !key || !buildPipelineGraphUrl || !prBranch || !apiUrlString) {
        logger.stepError("[${className}]: Missing required environment variables",
            new IllegalStateException("[${className}]: Missing required environment variables."))
    }

    // 3. Create API Request Body and API URL
    try {
        requestBody = JsonOutput.toJson([
            key        : key,
            state      : status,
            description: description,
            url        : buildPipelineGraphUrl,
            refname    : prBranch
        ])
        logger.stepProcessing("[${className}]: Target API URL: ${apiUrlString}")
        logger.stepProcessing("[${className}]: Request Body: ${requestBody}")
    } catch (Exception e) {
        logger.stepError("[${className}]: Exception occurred during API request", e)
    }
    return [apiUrlString: apiUrlString, requestBody: requestBody, method: method]
}
