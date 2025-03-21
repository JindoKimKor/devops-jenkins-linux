package resource

class StageResults {
    static def stageResults = [
        'SUCCESS': 'SUCCESS',
        'FAILURE': 'FAILURE',
        'ABORTED': 'ABORTED',
        'SKIPPED': 'SKIPPED'
    ]

    static def getStageResults() {
        return stageResults
    }
}