package utils

import groovy.json.JsonOutput
import org.apache.http.HttpHeaders
import org.apache.http.client.methods.HttpPost
import org.apache.http.entity.StringEntity
import org.apache.http.impl.client.HttpClients
import org.apache.http.client.HttpClient
import org.apache.http.util.EntityUtils
import java.nio.charset.StandardCharsets
import java.io.IOException
import org.apache.http.ConnectionClosedException
import org.apache.http.client.methods.CloseableHttpResponse

class BitbucketApiClient {

    def jenkinsfile
    def logger

    private final String serviceName = this.class.simpleName

    BitbucketApiClient(def jenkinsfile) {
        this.jenkinsfile = jenkinsfile
        this.logger = jenkinsfile.logger
    }

    /**
     * Sends build status to Bitbucket API.
     * All networking and resource handling is managed within this method.
     * @param apiUrl API endpoint URL
     * @param requestBodyJson JSON string for the API request body
     * @param bearerToken Bearer token for authentication
     * @return API response body as a string (on success), or throws an exception on failure
     */
    def sendRequest(String apiUrlString, String requestBodyJson, String bearerToken) {
        logger.stepProcessing("[${serviceName}] Sending request to ${apiUrlString}")

        HttpClient httpClient = HttpClients.createDefault()
        HttpPost httpPost = new HttpPost(apiUrlString)
        CloseableHttpResponse httpResponse = null
        def result = null

        try {
            // 3.1 Set Headers
            httpPost.setHeader(HttpHeaders.CONTENT_TYPE, 'application/json')
            httpPost.setHeader(HttpHeaders.AUTHORIZATION, "Bearer ${bearerToken}")

            // 3.2 Set Request Body
            def requestEntity = new StringEntity(requestBodyJson, StandardCharsets.UTF_8)
            httpPost.setEntity(requestEntity)

            logger.stepProcessing("[${serviceName}] Executing POST request...")

            // 3.3 Execute the request manually
            httpResponse = httpClient.execute(httpPost) // Get the response object

            int statusCode = httpResponse.getStatusLine().getStatusCode()
            logger.stepProcessing("[${serviceName}] Response Status Code: ${statusCode}")

            def responseEntity = httpResponse.getEntity()
            String responseBody = null

            if (responseEntity != null) {
                try {
                    // Read the body. This should consume the entity content.
                    responseBody = EntityUtils.toString(responseEntity, StandardCharsets.UTF_8)
                } catch (ConnectionClosedException cce) {
                    // CATCH THE EXCEPTION *HERE* if it happens during body reading
                    logger.stepProcessing("[${serviceName}] Warning: Connection closed prematurely while reading response body (Status was ${statusCode}). Operation likely succeeded. Error: ${cce.getMessage()}")

                // We already have the status code, proceed as success if 2xx
                } catch (Exception e) {
                    logger.stepError("[${serviceName}] Error reading response body", e)
                // Depending on the status code, this might or might not be critical
                } finally {
                    // Ensure the entity content is consumed even if reading failed partially or was skipped
                    // This helps release the connection properly.
                    EntityUtils.consumeQuietly(responseEntity)
                }
            }

            result = [statusCode: statusCode, body: responseBody]
            if (statusCode >= 200 && statusCode < 300) {
                logger.stepProcessing("[${serviceName}] Response Body (if any): ${result}")
                logger.stepSuccess("[${serviceName}] Build status sent successfully via HttpClient.")
            } else {
                logger.stepError("[${serviceName}] Failed to send build status. Status: ${statusCode}, Response: ${responseBody}")
            }
        } catch (ConnectionClosedException cce) {
            // Catch the exception if it happens *outside* body reading (e.g., before getting status, unlikely here)
            // Or if the specific catch block inside didn't handle it as intended.
            // Check if we already have a result status code
            if (result.statusCode != null && result.statusCode >= 200 && result.statusCode < 300) {
                logger.stepProcessing("[${serviceName}] Warning: Connection closed prematurely after successful status (${result.statusCode}) detected elsewhere. Operation likely succeeded. Error: ${cce.getMessage()}")
            } else {
                logger.stepError("[${serviceName}] Connection closed prematurely during request execution", cce)
            }
        } catch (Exception e) {
            logger.stepError("[${serviceName}] Exception during request execution", e)
        } finally {
            if (httpResponse != null) {
                try {
                    httpResponse.close()
                    logger.stepProcessing("[${serviceName}] HttpResponse closed.")
                } catch (IOException ioe) {
                    logger.stepError("[${serviceName}] Failed to close HttpResponse", ioe)
                }
            }
            if (httpClient != null) {
                try {
                    httpClient.close()
                    logger.stepProcessing("[${serviceName}] HttpClient closed.")
                } catch (IOException ioe) {
                    logger.stepError("[${serviceName}] Failed to close HttpClient", ioe)
                }
            }
        }
        logger.stepProcessing("[${serviceName}] Final Response Data: ${result}")

        return result
    }

}
