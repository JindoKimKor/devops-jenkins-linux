import groovy.json.JsonOutput
import utils.BitbucketApiClient

/**
 * Creates a new build status against the specified commit using BitbucketApiClient.
 * If the specified key already exists, the existing status object will be overwritten.
 * https://developer.atlassian.com/cloud/bitbucket/rest/api-group-commit-statuses/#api-repositories-workspace-repo-slug-commit-commit-statuses-build-post
 * @param status The status to send.
 * @param description An optional description for the build status.
 */
void sendBuildStatusForCommit(String status, String description = '') {
    logger.stepStart('sendBuildStatusForCommit: Sending build status to Bitbucket Cloud API using BitbucketApiClient')

    final String buildUrlPipelineGraph = 'pipeline-graph/'
    final String credentialId = 'bitbucket-access-token'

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
        prCommit = env.GIT_COMMIT
        if (PR_STATE == 'MERGED') {
            key = env.BUILD_ID + '-Merge-Request'
        } else {
            key = env.BUILD_ID + '-Pull-Request'
        }
        buildPipelineGraphUrl = env.BUILD_URL + buildUrlPipelineGraph
        prBranch = env.GIT_BRANCH
        apiUrlString = "${jobRepo}/commit/${prCommit}/statuses/build"

        def payload = [
            key        : key,
            state      : status,
            description: description,
            url        : buildPipelineGraphUrl,
            refname    : prBranch
        ]
        requestBody = JsonOutput.toJson(payload)
    } catch (Exception e) {
        logger.stepError('sendBuildStatusForCommit: Failed to configure variables for sendBuildStatusForCommit', e)
    }

    // 2. Validate request variables
    if (!jobRepo || !prCommit || !key || !buildPipelineGraphUrl || !prBranch || !apiUrlString) {
        logger.stepError('sendBuildStatusForCommit: Missing required environment variables: JOB_REPO, PR_COMMIT, BUILD_ID, BUILD_URL, PR_BRANCH',
         new IllegalStateException('sendBuildStatusForCommit: Missing required environment variables for Bitbucket status update.'))
    }

    // 3. API Request Start using BitbucketApiClient
    logger.stepProcessing("sendBuildStatusForCommit: Target API URL: ${apiUrlString}")
    logger.stepProcessing("sendBuildStatusForCommit: Request Body: ${requestBody}")

    try {
        BitbucketApiClient bitbucketApiClient = new BitbucketApiClient(this)
        // Use Jenkins credentials binding
        withCredentials([string(credentialsId: credentialId, variable: 'bitbucketAccessToken')]) {
            def response = bitbucketApiClient.sendRequest(apiUrlString, requestBody, bitbucketAccessToken)
            logger.stepProcessing("sendBuildStatusForCommit Response: ${response}")
        }
    } catch (Exception e) {
        logger.stepError('sendBuildStatusForCommit: Exception occurred during HttpClient request', e)
    }
}
