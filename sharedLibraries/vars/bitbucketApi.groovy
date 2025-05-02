import java.net.URL
import utils.BitbucketApiUtil

/**
 * Creates a new build status against the specified commit.
 * If the specified key already exists, the existing status object will be overwritten.
 * https://developer.atlassian.com/cloud/bitbucket/rest/api-group-commit-statuses/#api-repositories-workspace-repo-slug-commit-commit-statuses-build-post
 * @param status The status to send.
 * @param description An optional description for the build status.
 */
void sendBuildStatusForCommit(String status, String description = '') {
    logger.stepStart('[sendBuildStatusForCommit] Sending build status to Bitbucket Cloud API...')

    final String buildUrlPipelineGraph = 'pipeline-graph/'
    final String credentialId = 'bitbucket-access-token'

    String jobRepo = ''
    String prCommit = ''
    String key = ''
    String buildPipelineGraphUrl = ''
    String prBranch = ''
    URL apiUrl = null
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
        apiUrl = new URL("${jobRepo}/commit/${prCommit}/statuses/build")

        // To associate a commit status to a pull request, the refname field must be set to the source branch of the pull request.
        requestBody = """
            {
                "key": "${key}",
                "state": "${status}",
                "description": "${description}",
                "url": "${buildPipelineGraphUrl}",
                "refname": "${prBranch}" 
            }
        """
    } catch (Exception e) {
        logger.stepError("Configuration failed, cannot send build status: ${e.message}")
    }

    // 2. Validate request variables
    if (!jobRepo || !prCommit || !key || !buildPipelineGraphUrl || !prBranch || !apiUrl) {
        logger.stepError('Missing required environment variables: JOB_REPO, PR_COMMIT, BUILD_ID, BUILD_URL, PR_BRANCH')
    }

    // 3. API Request Start
    logger.stepProcessing("[sendBuildStatusForCommit] Target API URL: ${apiUrl}")
    logger.stepProcessing("[sendBuildStatusForCommit] Request Body: ${requestBody}")

    BitbucketApiUtil apiClient = new BitbucketApiUtil(this)
    String apiResponse = null

    try {
        withCredentials([string(credentialsId: credentialId, variable: 'bitbucketAccessToken')]) {
            logger.stepProcessing('[sendBuildStatusForCommit] Calling BitbucketApiUtil.sendStatus...')
            apiResponse = apiClient.sendStatus(apiUrl, requestBody, bitbucketAccessToken)
            logger.stepProcessing('[sendBuildStatusForCommit] Call to BitbucketApiUtil.sendStatus completed.')
        }
        if (apiResponse != null) {
            logger.stepSuccess('[sendBuildStatusForCommit] Build status sent successfully.')
            logger.stepProcessing("[sendBuildStatusForCommit] API Response: ${apiResponse}")
        } else {
            logger.stepWarning('[sendBuildStatusForCommit] API call finished but response was null or empty.')
        }
    } catch (Exception e) {
        logger.stepError("[sendBuildStatusForCommit] Failed to execute API call via BitbucketApiUtil: ${e.message}")
        error("Failed to send build status to Bitbucket: ${e.message}")
    }
}
