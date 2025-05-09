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

class BitbucketApiService {

    def jenkinsfile
    def logger

    private final String serviceName = this.class.simpleName

    BitbucketApiService(def jenkinsfile) {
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
            logger.stepProcessing("${serviceName}: Executing ${request.getMethod()} request to ${request.getURI()}")
            httpResponse = httpClient.execute(request)

            int statusCode = httpResponse.getStatusLine().getStatusCode()
            logger.stepProcessing("${serviceName}: Response Status Code: ${statusCode}")

            // If the status code is in the 2xx range, return the response body
            if (statusCode >= 200 && statusCode < 300) {
                logger.stepProcessing("${serviceName}: Request successful. Status: ${statusCode}")
            } else {
                logger.stepError("${serviceName}: Failed to send build status. Status: ${statusCode}")
            }

            HttpEntity responseEntity = httpResponse.getEntity()
            String responseBody = null

            if (responseEntity != null) {
                try {
                    // Read the body. This should consume the entity content.
                    responseBody = EntityUtils.toString(responseEntity, StandardCharsets.UTF_8)
                } catch (ConnectionClosedException cce) {
                    // CATCH THE EXCEPTION *HERE* if it happens during body reading
                    logger.stepError("${serviceName}: Failed to read response body", cce)
                } catch (Exception e) {
                    logger.stepError("${serviceName}: Error reading response body", e)
                } finally {
                    // Ensure the entity content is consumed even if reading failed partially or was skipped
                    // This helps release the connection properly.
                    EntityUtils.consumeQuietly(responseEntity)
                }
            }
            result = [statusCode: statusCode, body: responseBody]
        } catch (UnknownHostException uhe) {
            logger.stepError("${serviceName}: Unable to resolve host - check DNS or URL", uhe)
        } catch (ConnectException ce) {
            logger.stepError("${serviceName}: Failed to establish TCP connection", ce)
        } catch (SocketTimeoutException ste) {
            logger.stepError("${serviceName}: Connection timed out - possible network issue", ste)
        } catch (SSLHandshakeException sslEx) {
            logger.stepError("${serviceName}: TLS Handshake failed - possible certificate error", sslEx)
        } catch (ConnectionClosedException cce) {
            // Catch the exception if it happens *outside* body reading (e.g., before getting status, unlikely here)
            // Or if the specific catch block inside didn't handle it as intended.
            // Check if we already have a result status code
            if (result.statusCode != null && result.statusCode >= 200 && result.statusCode < 300) {
                logger.stepWarning("${serviceName}: Warning: Connection closed prematurely after successful status (${result.statusCode}) Error: ${cce.getMessage()}")
            } else {
                logger.stepError("${serviceName}: Connection closed prematurely during request execution", cce)
            }
        } catch (IOException ioe) {
            logger.stepError("${serviceName}: I/O error occurred", ioe)
        } catch (Exception e) {
            logger.stepError("${serviceName}: Exception occurred during API request", e)
        } finally {
            if (httpResponse != null) {
                try {
                    httpResponse.close()
                    logger.stepProcessing("${serviceName}: HttpResponse closed.")
                } catch (IOException ioe) {
                    logger.stepError("${serviceName}: Failed to close HttpResponse", ioe)
                }
            }
            if (httpClient != null) {
                try {
                    httpClient.close()
                    logger.stepProcessing("${serviceName}: HttpClient closed.")
                } catch (IOException ioe) {
                    logger.stepError("${serviceName}: Failed to close HttpClient", ioe)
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
        // Configure request
        HttpGet httpGet = new HttpGet(apiUrlString)
        return executeRequest(httpGet, bearerToken)
    }

    /**
     * Sends a POST request with a JSON body.
     */
    def post(String apiUrlString, String requestBodyJson, String bearerToken) {
        HttpPost httpPost = new HttpPost(apiUrlString)
        // Configure headers
        httpPost.setHeader(HttpHeaders.CONTENT_TYPE, 'application/json')
        // Configure request body
        if (requestBodyJson != null) {
            def requestEntity = new StringEntity(requestBodyJson, StandardCharsets.UTF_8)
            httpPost.setEntity(requestEntity)
        }
        return executeRequest(httpPost, bearerToken)
    }

    /**
     * Sends a PUT request with a JSON body.
     */
    def put(String apiUrlString, String requestBodyJson, String bearerToken) {
        HttpPut httpPut = new HttpPut(apiUrlString)
        // Configure headers
        httpPut.setHeader(HttpHeaders.CONTENT_TYPE, 'application/json')
        // Configure request body
        if (requestBodyJson != null) {
            def requestEntity = new StringEntity(requestBodyJson, StandardCharsets.UTF_8)
            httpPut.setEntity(requestEntity)
        }
        return executeRequest(httpPut, bearerToken)
    }

    /**
     * Sends a DELETE request.
     */
    def delete(String apiUrlString, String bearerToken) {
        // Configure request
        HttpDelete httpDelete = new HttpDelete(apiUrlString)
        return executeRequest(httpDelete, bearerToken)
    }

}
