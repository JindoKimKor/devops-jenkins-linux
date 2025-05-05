import service.general.BitbucketApiService

/**
 * This function is used to encapsulate the bitbucket api action of sending a request into a reusable function
 *
 * @param bitbucketApiMap The map containing the bitbucket api request information
 */
def call(Map bitbucketApiMap) {
    final String className = this.class.simpleName
    logger.stepStart("${className}: bitbucketApiHelper execution started")
    try {
        BitbucketApiService bitbucketApiService = new BitbucketApiService(this)

        withCredentials([string(credentialsId: 'bitbucket-access-token', variable: 'bitbucketAccessToken')]) {
            if (bitbucketApiMap.method == 'POST') {
                return bitbucketApiService.post(
                    bitbucketApiMap.apiUrlString,
                    bitbucketApiMap.requestBody,
                    bitbucketAccessToken
                )
            }
            else if (bitbucketApiMap.method == 'GET') {
                return bitbucketApiService.get(
                    bitbucketApiMap.apiUrlString,
                    bitbucketAccessToken
                )
            }
        }
    } catch (Exception e) {
        logger.stepError("${className}: Exception occurred during bitbucketApiHelper execution", e)
    }
    logger.stepSuccess("${className}: bitbucketApiHelper execution completed")
}
