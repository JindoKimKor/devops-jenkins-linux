import service.general.HttpApiService

/**
 * This function is used to encapsulate the bitbucket api action of sending a request into a reusable function
 *
 * @param bitbucketApiMap The map containing the bitbucket api request information
 */
def call(Map bitbucketApiMap) {
    final String className = this.class.simpleName
    def apiResponse = null
    logger.stepStart("[${className}]: ${bitbucketApiMap} execution started")
    try {
        HttpApiService httpApiService = new HttpApiService(this)

        apiResponse = withCredentials(
            [string(credentialsId: 'bitbucket-access-token', variable: 'bitbucketAccessToken')]) {
            if (bitbucketApiMap.method == 'POST') {
                return httpApiService.post(
                    bitbucketApiMap.apiUrlString,
                    bitbucketApiMap.requestBody,
                    bitbucketAccessToken
                )
            }
            else if (bitbucketApiMap.method == 'GET') {
                return httpApiService.get(
                    bitbucketApiMap.apiUrlString,
                    bitbucketAccessToken
                )
            }
        }
        logger.stepSuccess("[${className}]: ${bitbucketApiMap} execution completed")
    } catch (Exception e) {
        logger.stepError("[${className}]: ${bitbucketApiMap} execution failed", e)
    }
    return apiResponse
}
