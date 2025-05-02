import resource.Status
import groovy.json.JsonOutput
import javax.net.ssl.SSLHandshakeException
import javax.net.ssl.SSLSocket
import javax.net.ssl.SSLSocketFactory
import java.net.Socket
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.net.URL
import java.io.OutputStream
import java.io.OutputStreamWriter
import java.io.PrintWriter
import java.io.InputStream
import java.io.InputStreamReader
import java.io.BufferedReader
import java.nio.charset.StandardCharsets
import java.util.stream.Collectors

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
    final int port = 443

    String jobRepo = ''
    String prCommit = ''
    String key = ''
    String buildPipelineGraphUrl = ''
    String prBranch = ''
    URL apiUrl = null
    String requestBody = ''
    byte[] requestBodyBytes = ''
    String httpRequest = ''
    String response = ''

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
        // To associate a commit status to a pull request, the refname field must be set to the source branch of the pull request.
        prBranch = env.GIT_BRANCH
        apiUrl = new URL("${jobRepo}/commit/${prCommit}/statuses/build")

        requestBody = """
            {
                "key": "${key}",
                "state": "${status}",
                "description": "${description}",
                "url": "${buildPipelineGraphUrl}",
                "refname": "${prBranch}"
            }
        """
        requestBodyBytes = requestBody.getBytes(StandardCharsets.UTF_8)
    } catch (Exception e) {
        logger.stepError("Failed to validate environment variables for sendBuildStatusForCommit: ${e.message}")
    }

    // 2. Validate request variables
    if (!jobRepo || !prCommit || !key || !buildPipelineGraphUrl || !prBranch || !apiUrl) {
        logger.stepError('Missing required environment variables: JOB_REPO, PR_COMMIT, BUILD_ID, BUILD_URL, PR_BRANCH')
    }

    // 3. API Request Start
    logger.stepProcessing("[sendBuildStatusForCommit] Target API URL: ${apiUrl}")

    // 3.1. Initialize variables
    Socket plainSocket = null
    SSLSocketFactory factory = null
    SSLSocket sslSocket = null
    final Boolean autoCloseSocket = true
    String host = ''
    String path = ''

    OutputStream outputStream = null
    OutputStreamWriter outputStreamWriter = null
    PrintWriter printWriter = null
    InputStream inputStream = null
    InputStreamReader inputStreamReader = null
    BufferedReader bufferedReader = null

    try {
        host = apiUrl.getHost()
        path = apiUrl.getPath()
        // 3.2. Create and connect general socket (TCP 3-way Handshake)
        plainSocket = new Socket(host, port)
        logger.stepProcessing("[sendBuildStatusForCommit] TCP socket connection established: ${plainSocket}")

        // 3.3. Wrap the plain socket with SSL socket (TLS 1.2 Handshake)
        factory = (SSLSocketFactory) SSLSocketFactory.getDefault()
        // autoCloseSocket auto-closes the underlying socket, plainSocket, when the SSLSocket is closed
        sslSocket = (SSLSocket) factory.createSocket(plainSocket, host, port, autoCloseSocket)

        // 3.4. Start TLS Handshake
        sslSocket.startHandshake()
        logger.stepProcessing("[sendBuildStatusForCommit] TLS Handshake completed: ${sslSocket}")
        logger.stepProcessing("[sendBuildStatusForCommit] Cipher suite: ${sslSocket.getSession().getCipherSuite()}")

        // 3.5. Send HTTPS Request using the SSL socket
        logger.stepProcessing('[sendBuildStatusForCommit] Sending HTTPS Request using the SSL socket...')
        try {
            outputStream = sslSocket.getOutputStream()
            outputStreamWriter = new OutputStreamWriter(outputStream, StandardCharsets.UTF_8)
            printWriter = new PrintWriter(outputStreamWriter, true)
            inputStream = sslSocket.getInputStream()
            inputStreamReader = new InputStreamReader(inputStream, StandardCharsets.UTF_8)
            bufferedReader = new BufferedReader(inputStreamReader)
            withCredentials([string(credentialsId: credentialId, variable: 'bitbucketAccessToken')]) {
                httpRequest = "POST ${path} HTTP/1.1\r\n"
                httpRequest += "Host: ${host}\r\n"
                httpRequest += 'Content-Type: application/json\r\n'
                httpRequest += "Authorization: Bearer ${bitbucketAccessToken}\r\n"
                httpRequest += "Content-Length: ${requestBodyBytes.length}\r\n"
                httpRequest += '\r\n'
                httpRequest += requestBody

                logger.stepProcessing("[sendBuildStatusForCommit] HTTP Request: ${httpRequest}")
                printWriter.print(httpRequest)
                logger.stepProcessing('[sendBuildStatusForCommit] HTTP Request written to output stream')
                printWriter.flush()
                logger.stepProcessing('[sendBuildStatusForCommit] HTTP Request flushed to output stream')
            }
            logger.stepProcessing('[sendBuildStatusForCommit] HTTP Request sent successfully.')

            // 3.6. Read the response
            logger.stepProcessing('[sendBuildStatusForCommit] Reading response...')
            response = bufferedReader.lines().collect(Collectors.joining('\n'))
            logger.stepProcessing("[sendBuildStatusForCommit] Response: ${response}")
        } catch (IOException e) {
            logger.stepError("Failed to read response from Bitbucket Cloud API: ${e}")
        } catch (Exception e) {
            logger.stepError("Failed to send HTTPS request to Bitbucket Cloud API: ${e}")
        }
    } catch (UnknownHostException e) {
        logger.stepError("DNS resolution failed: ${e.message}")
    } catch (SSLHandshakeException e) {
        logger.stepError("SSL Handshake Exception: ${e.message}")
    } catch (IOException e) {
        logger.stepError("IO Exception: ${e.message}")
    } catch (Exception e) {
        logger.stepError("General Exception: ${e.message}")
    } finally {
        // 3.7.1. Close BufferedReader
        if (bufferedReader != null) {
            try {
                bufferedReader.close()
                logger.stepProcessing('[sendBuildStatusForCommit] BufferedReader closed.')
            } catch (IOException e) {
                logger.stepError("Failed to close BufferedReader: ${e.message}")
            }
        }
        // 3.7.2. Close InputStreamReader if BufferedReader.close() fails
        if (inputStreamReader != null) {
            try {
                inputStreamReader.close()
                logger.stepProcessing('[sendBuildStatusForCommit] InputStreamReader closed.')
            } catch (IOException e) {
                logger.stepError("Failed to close InputStreamReader: ${e.message}")
            }
        }
        // 3.7.3. Close InputStream if InputStreamReader.close() fails
        if (inputStream != null) {
            try {
                inputStream.close()
                logger.stepProcessing('[sendBuildStatusForCommit] InputStream closed.')
            } catch (IOException e) {
                logger.stepError("Failed to close InputStream: ${e.message}")
            }
        }

        // 3.7.4. Close PrintWriter, including flush
        if (printWriter != null) {
            // PrintWriter is closed() does not throw an exception and can set internal state flags
            printWriter.close()
            logger.stepProcessing('[sendBuildStatusForCommit] PrintWriter closed.')
            if (printWriter.checkError()) { // Check for error flag after closing
                logger.stepError('Error flag set on PrintWriter after closing.')
            }
        }
        // 3.7.5. Close OutputStreamWriter if PrintWriter.close() fails
        if (outputStreamWriter != null) {
            try {
                outputStreamWriter.close()
                logger.stepProcessing('[sendBuildStatusForCommit] OutputStreamWriter closed.')
            } catch (IOException e) {
                logger.stepError("Failed to close OutputStreamWriter: ${e.message}")
            }
        }
        // 3.7.6. Close OutputStream if OutputStreamWriter.close() fails
        if (outputStream != null) {
            try {
                outputStream.close()
                logger.stepProcessing('[sendBuildStatusForCommit] OutputStream closed.')
            } catch (IOException e) {
                logger.stepError("Failed to close OutputStream: ${e.message}")
            }
        }

        // 3.7.7. Close the socket (plainSocket auto-closes when sslSocket is closed)
        if (sslSocket != null && !sslSocket.isClosed()) {
            try {
                logger.stepProcessing('[sendBuildStatusForCommit] Closing SSL socket...')
                sslSocket.close()
                logger.stepProcessing('[sendBuildStatusForCommit] SSL socket closed successfully.')
            } catch (IOException e) {
                logger.stepError("Failed to close SSL socket: ${e.message}")
            } catch (Exception e) {
                logger.stepError("General Exception: ${e.message}")
            }
        }
        // 3.7.8. Preparation closing plain socket if an error occurred before SSL socket creation
        else if ((plainSocket != null && !plainSocket.isClosed())) {
            try {
                logger.stepProcessing('[sendBuildStatusForCommit] Closing plain socket...')
                plainSocket.close()
                logger.stepProcessing('[sendBuildStatusForCommit] Plain socket closed successfully.')
            } catch (IOException e) {
                logger.stepError("Failed to close plain socket: ${e.message}")
            } catch (Exception e) {
                logger.stepError("General Exception: ${e.message}")
            }
        }
    }
    logger.stepSuccess('[sendBuildStatusForCommit] Build status sent successfully.')
}
