import resource.Status
import groovy.json.JsonOutput
import javax.net.ssl.SSLHandshakeException
import javax.net.ssl.SSLSocket
import javax.net.ssl.SSLSocketFactory
import java.io.*
import java.net.Socket
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.nio.charset.StandardCharsets
import java.net.URL

/**
 * Creates a new build status against the specified commit.
 * If the specified key already exists, the existing status object will be overwritten.
 * https://developer.atlassian.com/cloud/bitbucket/rest/api-group-commit-statuses/#api-repositories-workspace-repo-slug-commit-commit-statuses-build-post
 * @param status The status to send.
 * @param description An optional description for the build status.
 */
void sendBuildStatusForCommit(String status, String description = '') {
    logger.stepStart('[sendBuildStatusForCommit] Sending build status to Bitbucket Cloud API...')

    String jobRepo = ''
    String prCommit = ''
    String buildId = ''
    String buildUrl = ''
    String prBranch = ''
    String credentialId = ''
    String url = ''

    try {
        // 1. Configure environment variables
        jobRepo = env.JOB_REPO
        prCommit = env.PR_COMMIT
        buildId = env.BUILD_ID
        buildUrl = env.BUILD_URL
        // To associate a commit status to a pull request, the refname field must be set to the source branch of the pull request.
        prBranch = env.GIT_BRANCH
        credentialId = 'bitbucket-access-token'

    } catch (Exception e) {
        logger.stepError("Failed to validate environment variables for sendBuildStatusForCommit: ${e.message}")
    }

    // 2 Validate Environment Variables
    if (!jobRepo || !prCommit || !buildId || !buildUrl || !prBranch || !credentialId) {
        logger.stepError('Missing required environment variables: JOB_REPO, PR_COMMIT, BUILD_ID, BUILD_URL, PR_BRANCH, CREDENTIAL_ID')
    }

    url = "${jobRepo}/commit/${prCommit}/statuses/build"
    logger.stepProcessing("[sendBuildStatusForCommit] Target API URL: ${url}")

    URL jobRepoUrl = new URL(jobRepo)
    Socket socket = new Socket(jobRepoUrl.getHost(), jobRepoUrl.getPort())
    socket.close()

    String payload = ''
    try {
        payload = """
            {
                "key": "${buildId}",
                "state": "${status}",
                "description": "${description}",
                "url": "${buildUrl}",
                "refname": "${prBranch}"
            }
        """
    } catch (Exception e) {
        logger.stepError("Failed to build payload: ${e.message}")
    }

    String requestBody = ''
    try {
        requestBody = JsonOutput.toJson(payload)
        logger.stepProcessing("[sendBuildStatusForCommit] Request body: ${requestBody}")
    } catch (Exception e) {
        logger.stepError("Failed to build request body: ${e.message}")
    }

    try {
        withCredentials([string(credentialsId: credentialId, variable: 'BITBUCKET_ACCESS_TOKEN')]) {
            def headers = [
                [name: 'Authorization', value: "Bearer ${BITBUCKET_ACCESS_TOKEN}"],
                [name: 'Content-Type', value: 'application/json'],
                [name: 'Accept', value: 'application/json']
            ]

            logger.stepProcessing('[sendBuildStatusForCommit] Sending build status to Bitbucket Cloud API...')
            def response = httpRequest(
                url: url,
                method: 'POST',
                customHeaders: headers,
                requestBody: requestBody,
                quiet: true
            )

            logger.stepProcessing("[sendBuildStatusForCommit] Response: ${response.status}")
            if (response.status >= 200 && response.status < 300) {
                logger.stepSuccess('[sendBuildStatusForCommit] Build status sent successfully.')
            } else {
                String errorMessage = "[sendBuildStatusForCommit] Failed to send build status. Status code: ${response.status}"
                if (response.content) {
                    errorMessage += "\nResponse: ${response.content}"
                }
                logger.stepFailed(errorMessage)
                throw new Exception()
            }
        }
    } catch (Exception e) {
        logger.stepError("[sendBuildStatusForCommit] An error occurred while sending build status: ${e.message}")
    }
}
