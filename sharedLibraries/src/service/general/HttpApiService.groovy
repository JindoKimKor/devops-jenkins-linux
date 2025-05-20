package service.general

import org.apache.http.client.methods.*
import org.apache.http.HttpEntity
import org.apache.http.HttpHeaders
import org.apache.http.HttpResponse
import org.apache.http.client.HttpClient
import org.apache.http.entity.StringEntity
import org.apache.http.impl.client.HttpClients
import org.apache.http.util.EntityUtils
import java.nio.charset.StandardCharsets
import org.apache.http.ConnectionClosedException
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLHandshakeException

class HttpApiService {

    def jenkinsfile
    def logger

    private final String logPrefix = "[${this.class.simpleName}]: 🌐"

    HttpApiService(def jenkinsfile) {
        this.jenkinsfile = jenkinsfile
        this.logger = jenkinsfile.logger
    }

    /**
     * Executes an HTTP request.
     */
    private def executeRequest(HttpUriRequest request, String bearerToken) {
        HttpClient httpClient = HttpClients.createDefault()
        CloseableHttpResponse httpResponse = null
        def result = null

        try {
            request.setHeader(HttpHeaders.AUTHORIZATION, "Bearer ${bearerToken}")

            // Execute the request and get the response
            logger.stepProcessing("${logPrefix}Executing ${request.getMethod()} request to ${request.getURI()}")
            httpResponse = httpClient.execute(request)

            int statusCode = httpResponse.getStatusLine().getStatusCode()
            logger.stepProcessing("${logPrefix}Response Status Code: ${statusCode}")

            // If the status code is in the 2xx range, return the response body
            if (statusCode >= 200 && statusCode < 300) {
                logger.stepProcessing("${logPrefix}Request successful. Status: ${statusCode}")
            } else {
                logger.stepError("${logPrefix}Failed to send build status. Status: ${statusCode}")
            }

            HttpEntity responseEntity = httpResponse.getEntity()
            String responseBody = null

            if (responseEntity != null) {
                try {
                    // Read the body. This should consume the entity content.
                    responseBody = EntityUtils.toString(responseEntity, StandardCharsets.UTF_8)
                } catch (ConnectionClosedException cce) {
                    // CATCH THE EXCEPTION *HERE* if it happens during body reading
                    logger.stepError("${logPrefix}Failed to read response body", cce)
                } catch (Exception e) {
                    logger.stepError("${logPrefix}Error reading response body", e)
                } finally {
                    // Ensure the entity content is consumed even if reading failed partially or was skipped
                    // This helps release the connection properly.
                    EntityUtils.consumeQuietly(responseEntity)
                }
            }

            result = [
                statusCode: statusCode,
                success: (statusCode >= 200 && statusCode < 300),
                body: responseBody
            ]
        } catch (UnknownHostException uhe) {
            logger.stepError("${logPrefix}Unable to resolve host - check DNS or URL", uhe)
        } catch (ConnectException ce) {
            logger.stepError("${logPrefix}Failed to establish TCP connection", ce)
        } catch (SocketTimeoutException ste) {
            logger.stepError("${logPrefix}Connection timed out - possible network issue", ste)
        } catch (SSLHandshakeException sslEx) {
            logger.stepError("${logPrefix}TLS Handshake failed - possible certificate error", sslEx)
        } catch (ConnectionClosedException cce) {
            // Catch the exception if it happens *outside* body reading (e.g., before getting status, unlikely here)
            // Or if the specific catch block inside didn't handle it as intended.
            // Check if we already have a result status code
            if (result.statusCode != null && result.statusCode >= 200 && result.statusCode < 300) {
                logger.stepWarning("${logPrefix}Warning: Connection closed prematurely after successful status (${result.statusCode}) Error: ${cce.getMessage()}")
            } else {
                logger.stepError("${logPrefix}Connection closed prematurely during request execution", cce)
            }
        } catch (IOException ioe) {
            logger.stepError("${logPrefix}I/O error occurred", ioe)
        } catch (Exception e) {
            logger.stepError("${logPrefix}Exception occurred during API request", e)
        } finally {
            if (httpResponse != null) {
                try {
                    httpResponse.close()
                    logger.stepProcessing("${logPrefix}HttpResponse closed.")
                } catch (IOException ioe) {
                    logger.stepError("${logPrefix}Failed to close HttpResponse", ioe)
                }
            }
            if (httpClient != null) {
                try {
                    httpClient.close()
                    logger.stepProcessing("${logPrefix}HttpClient closed.")
                } catch (IOException ioe) {
                    logger.stepError("${logPrefix}Failed to close HttpClient", ioe)
                }
            }
        }
        return result
    }

    // ================================================================
    // Public API Methods (HTTP Method)
    // ================================================================

    /**
     * Sends a GET request.
     */
    def get(String apiUrlString, String bearerToken) {
        HttpGet httpGet = new HttpGet(apiUrlString)
        logger.stepProcessing("${logPrefix}Sending GET request to ${apiUrlString}")
        return executeRequest(httpGet, bearerToken)
    }

    /**
     * Sends a POST request with a JSON body.
     */
    def post(String apiUrlString, String requestBodyJson, String bearerToken) {
        HttpPost httpPost = new HttpPost(apiUrlString)
        httpPost.setHeader(HttpHeaders.CONTENT_TYPE, 'application/json')
        if (requestBodyJson != null) {
            def requestEntity = new StringEntity(requestBodyJson, StandardCharsets.UTF_8)
            httpPost.setEntity(requestEntity)
        }
        logger.stepProcessing("${logPrefix}Sending POST request to ${apiUrlString}")
        return executeRequest(httpPost, bearerToken)
    }

    /**
     * Sends a PUT request with a JSON body.
     */
    def put(String apiUrlString, String requestBodyJson, String bearerToken) {
        HttpPut httpPut = new HttpPut(apiUrlString)
        httpPut.setHeader(HttpHeaders.CONTENT_TYPE, 'application/json')
        if (requestBodyJson != null) {
            def requestEntity = new StringEntity(requestBodyJson, StandardCharsets.UTF_8)
            httpPut.setEntity(requestEntity)
        }
        logger.stepProcessing("${logPrefix}Sending PUT request to ${apiUrlString}")
        return executeRequest(httpPut, bearerToken)
    }

    /**
     * Sends a DELETE request.
     */
    def delete(String apiUrlString, String bearerToken) {
        HttpDelete httpDelete = new HttpDelete(apiUrlString)
        logger.stepProcessing("${logPrefix}Sending DELETE request to ${apiUrlString}")
        return executeRequest(httpDelete, bearerToken)
    }

}
