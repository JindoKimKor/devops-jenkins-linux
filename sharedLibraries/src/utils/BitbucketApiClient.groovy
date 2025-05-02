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
        def response = null

        try {
            // 3.1 Set Headers
            httpPost.setHeader(HttpHeaders.CONTENT_TYPE, 'application/json')
            httpPost.setHeader(HttpHeaders.AUTHORIZATION, "Bearer ${bearerToken}")

            // 3.2 Set Request Body
            def requestEntity = new StringEntity(requestBodyJson, StandardCharsets.UTF_8)
            httpPost.setEntity(requestEntity)

            logger.stepProcessing("[${serviceName}] Executing POST request...")

            // 3.3 Execute the request and get the response
            response = httpClient.execute(httpPost, { httpResponse ->
                int statusCode = httpResponse.getStatusLine().getStatusCode()
                logger.stepProcessing("[${serviceName}] Response Status Code: ${statusCode}")

                def responseEntity = httpResponse.getEntity()
                String responseBody = responseEntity ? EntityUtils.toString(responseEntity, StandardCharsets.UTF_8) : null

                if (statusCode >= 200 && statusCode < 300) {
                    logger.stepProcessing("[${serviceName}] Response Body: ${responseBody}")
                    logger.stepSuccess("[${serviceName}] Build status sent successfully via HttpClient.")
                } else {
                    logger.stepError("[${serviceName}] Failed to send build status. Status: ${statusCode}, Response: ${responseBody}", new RuntimeException("Bitbucket API request failed with status ${statusCode}"))
                }

                // EntityUtils.consumeQuietly(responseEntity)
                return [statusCode: statusCode, body: responseBody]
            })
            logger.stepProcessing("[${serviceName}] Response: ${response}")
            return response
        } catch (Exception e) {
            logger.stepError("[${serviceName}] Exception during request execution", e)
        } finally {
            try {
                httpClient.close()
                logger.stepProcessing("[${serviceName}] HttpClient closed.")
            } catch (IOException ioe) {
                logger.stepError("[${serviceName}] Failed to close HttpClient", ioe)
            }
        }
        return response
    }

}
