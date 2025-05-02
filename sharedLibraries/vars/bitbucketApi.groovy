import org.apache.http.client.methods.HttpPost
import org.apache.http.entity.StringEntity
import org.apache.http.impl.client.HttpClients
import org.apache.http.util.EntityUtils
import org.apache.http.HttpHeaders
import groovy.json.JsonOutput
import java.net.URL
import java.nio.charset.StandardCharsets
import java.io.IOException

/**
 * Creates a new build status against the specified commit using Apache HttpClient.
 * If the specified key already exists, the existing status object will be overwritten.
 * https://developer.atlassian.com/cloud/bitbucket/rest/api-group-commit-statuses/#api-repositories-workspace-repo-slug-commit-commit-statuses-build-post
 * @param status The status to send.
 * @param description An optional description for the build status.
 */
void sendBuildStatusForCommit(String status, String description = '') {
    logger.stepStart('[sendBuildStatusForCommit] Sending build status to Bitbucket Cloud API using HttpClient...')

    final String buildUrlPipelineGraph = 'pipeline-graph/'
    final String credentialId = 'bitbucket-access-token'

    String jobRepo = ''
    String prCommit = ''
    String key = ''
    String buildPipelineGraphUrl = ''
    String prBranch = ''
    String apiUrlString = '' // Use String for URL with HttpClient
    String requestBody = ''

    try {
        // 1. Configure request variables
        // Assuming 'env' and 'PR_STATE' are provided by the Jenkins pipeline environment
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
        // Log the full exception and halt the pipeline via logger.stepError's internal error() call
        logger.stepError('Failed to configure variables for sendBuildStatusForCommit', e)
        // No need to re-throw 'e' as logger.stepError handles halting
        return // Exit the function early after error
    }

    // 2. Validate request variables
    if (!jobRepo || !prCommit || !key || !buildPipelineGraphUrl || !prBranch || !apiUrlString) {
        logger.stepError('Missing required environment variables: JOB_REPO, PR_COMMIT, BUILD_ID, BUILD_URL, PR_BRANCH',
         new IllegalStateException('Missing required environment variables for Bitbucket status update.'))
        return
    }

    // 3. API Request Start using HttpClient
    logger.stepProcessing("[sendBuildStatusForCommit] Target API URL: ${apiUrlString}")
    logger.stepProcessing("[sendBuildStatusForCommit] Request Body: ${requestBody}")

    // Create HttpClient instance.
    def httpClient = HttpClients.createDefault()
    def httpPost = new HttpPost(apiUrlString)

    try {
        // Use Jenkins credentials binding
        withCredentials([string(credentialsId: credentialId, variable: 'bitbucketAccessToken')]) {
            // 3.1 Set Headers
            httpPost.setHeader(HttpHeaders.CONTENT_TYPE, 'application/json')
            httpPost.setHeader(HttpHeaders.AUTHORIZATION, "Bearer ${bitbucketAccessToken}")

            // 3.2 Set Request Body
            def requestEntity = new StringEntity(requestBody, StandardCharsets.UTF_8)
            httpPost.setEntity(requestEntity)

            logger.stepProcessing('[sendBuildStatusForCommit] Executing POST request...')

            // 3.3 Execute the request and get the response
            def response = httpClient.execute(httpPost, { httpResponse ->
                int statusCode = httpResponse.getStatusLine().getStatusCode()
                logger.stepProcessing("[sendBuildStatusForCommit] Response Status Code: ${statusCode}")

                def responseEntity = httpResponse.getEntity()
                String responseBody = responseEntity ? EntityUtils.toString(responseEntity, StandardCharsets.UTF_8) : null

                if (statusCode >= 200 && statusCode < 300) {
                    logger.stepProcessing("[sendBuildStatusForCommit] Response Body: ${responseBody}")
                    logger.stepSuccess('[sendBuildStatusForCommit] Build status sent successfully via HttpClient.')
                } else {
                    logger.stepError("[sendBuildStatusForCommit] Failed to send build status. Status: ${statusCode}, Response: ${responseBody}", new RuntimeException("Bitbucket API request failed with status ${statusCode}"))
                }

                EntityUtils.consumeQuietly(responseEntity)
                return [statusCode: statusCode, body: responseBody]
            })
            logger.stepProcessing("[sendBuildStatusForCommit] Response: ${response}")
        }
    } catch (Exception e) {
        logger.stepError('Exception occurred during HttpClient request', e)
    } finally {
        try {
            httpClient.close()
            logger.stepProcessing('[sendBuildStatusForCommit] HttpClient closed.')
        } catch (IOException ioe) {
            logger.stepError('Failed to close HttpClient', ioe)
        }
    }
}
