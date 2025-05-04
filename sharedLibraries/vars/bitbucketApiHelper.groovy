import utils.BitbucketApiLibrary
import service.general.BitbucketApiService

def call(Closure bitbucketApiClosure, List args = []) {
    final String className = this.class.simpleName
    // Step Start logging is implemented in BitbucketApiLibrary
    try {
        Map bitbucketApiMap = bitbucketApiClosure(*args)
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
