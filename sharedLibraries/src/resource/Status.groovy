package resource

class Status {

    static final Map<String, String> STAGE_STATUS = [
        'SUCCESS': 'SUCCESS',
        'UNSTABLE': 'UNSTABLE',
        'FAILURE': 'FAILURE',
        'ABORTED': 'ABORTED',
        'SKIPPED': 'SKIPPED'
    ]

    static final Map<String, String> BUILD_STATUS = [
        'SUCCESS': 'SUCCESS',
        'UNSTABLE': 'UNSTABLE',
        'FAILURE': 'FAILURE',
        'ABORTED': 'ABORTED',
        'NOT_BUILT': 'NOT_BUILT'
    ]

    // https://developer.atlassian.com/cloud/bitbucket/rest/api-group-commit-statuses/#api-repositories-workspace-repo-slug-commit-commit-statuses-build-post-request-body
    static final Map<String, String> COMMIT_STATUS = [
        'SUCCESSFUL': 'SUCCESSFUL',
        'INPROGRESS': 'INPROGRESS',
        'FAILED': 'FAILED',
        'STOPPED': 'STOPPED'
    ]

}
