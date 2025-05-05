import service.general.BitbucketApiService

/**
 * This function is used to encapsulate the bitbucket api action of sending a request into a reusable function
 *
 * @param bitbucketApiMap The map containing the bitbucket api request information
 */
def call(Map bitbucketApiMap) {
    final String className = this.class.simpleName
    // Step Start logging is implemented in BitbucketApiLibrary
    try {
        BitbucketApiService bitbucketApiService = new BitbucketApiService(this)
        if (bitbucketApiMap.method == 'POST') {
            bitbucketApiService.sendRequest(bitbucketApiMap.apiUrlString, bitbucketApiMap.requestBody)
        }
        else if (bitbucketApiMap.method == 'GET') {
            bitbucketApiService.sendRequest(bitbucketApiMap.apiUrlString)
        }
    } catch (Exception e) {
        logger.stepError("${className}: Exception occurred during bitbucketApiClosure execution", e)
    }
    logger.stepEnd("${className}: bitbucketApiHelper execution completed")
}
