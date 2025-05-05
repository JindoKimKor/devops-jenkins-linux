import resource.Status
import groovy.json.JsonOutput

def createBuildStatusForCommit(String status, String description = '') {
    final String className = this.class.simpleName
    final String buildUrlPipelineGraphSuffix = 'pipeline-graph/'

    logger.stepStart("${className}: Starting createBuildStatusForCommit execution")
    if (!(status in Status.COMMIT_STATUS.values())) {
        logger.stepError("${className}: Invalid status: ${status}",
            new IllegalArgumentException("${className}: Invalid status: ${status}"))
    }

    // 1. Configure request variables
    String jobRepo = env.JOB_REPO
    String prCommit = env.GIT_COMMIT
    String key = env.PR_STATE == 'MERGED' ?
        env.BUILD_ID + '-Merge-Request' :
        env.BUILD_ID + '-Pull-Request'
    String buildPipelineGraphUrl = env.BUILD_URL + buildUrlPipelineGraphSuffix
    String prBranch = env.GIT_BRANCH
    String apiUrlString = ''
    String requestBody = ''
    String method = 'POST'

    // 2. Validate request variables
    if (!jobRepo || !prCommit || !key || !buildPipelineGraphUrl || !prBranch || !apiUrlString) {
        logger.stepError("${className}: Missing required environment variables",
            new IllegalStateException("${className}: Missing required environment variables."))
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
        apiUrlString = "${jobRepo}/commit/${prCommit}/statuses/build"
        logger.stepProcessing("${className}: Target API URL: ${apiUrlString}")
        logger.stepProcessing("${className}: Request Body: ${requestBody}")
    } catch (Exception e) {
        logger.stepError("${className}: Exception occurred during API request", e)
    }
    return [apiUrlString: apiUrlString, requestBody: requestBody, method: method]
}
