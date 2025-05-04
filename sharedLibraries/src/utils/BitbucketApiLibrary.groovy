package utils

import groovy.json.JsonOutput
import resource.Status

class BitbucketApiLibrary {

    def jenkins
    def logger

    private final String className = this.class.simpleName
    private final String buildUrlPipelineGraphSuffix = 'pipeline-graph/'

    BitbucketApiLibrary(jenkins) {
        this.jenkins = jenkins
        this.logger = jenkins.logger
    }

    /**
     * Creates a build status against the specified commit.
     * @param status Build status (resource.Status.COMMIT_STATUS enum value)
     * @param description Build status description
     * @return Map [apiUrl: String, requestBody: String, method: String] or null on error
     */
    final Closure createBuildStatusForCommit = { String status, String description = '' ->
        logger.stepStart("${className}: Starting createBuildStatusForCommit execution")
        if (!(status in Status.COMMIT_STATUS.values())) {
            logger.stepError("${className}: Invalid status: ${status}",
             new IllegalArgumentException("${className}: Invalid status: ${status}"))
        }

        // 1. Configure request variables
        String jobRepo = jenkins.env.JOB_REPO
        String prCommit = jenkins.env.GIT_COMMIT
        String key = jenkins.env.PR_STATE == 'MERGED' ?
            jenkins.env.BUILD_ID + '-Merge-Request' :
            jenkins.env.BUILD_ID + '-Pull-Request'
        String buildPipelineGraphUrl =
            jenkins.env.BUILD_URL + buildUrlPipelineGraphSuffix
        String prBranch = jenkins.env.GIT_BRANCH
        String apiUrlString = ''
        String requestBody = ''
        String method = 'POST'

        // 2. Validate request variables
        if (!jobRepo || !prCommit || !key || !buildPipelineGraphUrl || !prBranch || !apiUrlString) {
            logger.stepError("${className}: Missing required environment variables",
             new IllegalStateException("${className}: Missing required environment variables."))
        }

        // 3. Create API Request Body and API URL
        try {
            requestBody = JsonOutput.toJson([
                key        : key,
                state      : status,
                description: description,
                url        : buildPipelineGraphUrl,
                refname    : prBranch
            ])
            apiUrlString = "${jobRepo}/commit/${prCommit}/statuses/build"
            logger.stepProcessing("${className}: Target API URL: ${apiUrlString}")
            logger.stepProcessing("${className}: Request Body: ${requestBody}")
        } catch (Exception e) {
            logger.stepError("${className}: Exception occurred during API request", e)
        }
        return [apiUrlString: apiUrlString, requestBody: requestBody, method: method]
    }

}
