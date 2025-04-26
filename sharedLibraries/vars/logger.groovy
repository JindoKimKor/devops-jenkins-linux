final String STAGE_MARKER = '===== STAGE'
final String STEPS_MARKER = '--- STEPS'
final String STEP_MARKER = '➡️'
final String SUCCESS_MARKER = '✅'
final String FAILURE_MARKER = '❌'
final String ERROR_MARKER = '🔥'
final String INFO_MARKER = 'ℹ️'

void stageStart(String stageName) {
    echo "${this.STAGE_MARKER} Starting: [${stageName}] ${this.STAGE_MARKER}"
}

void stepsGroupStart(String groupName) {
    echo "${this.STEPS_MARKER} Starting Group: [${groupName}] ${this.STEPS_MARKER}"
}

void stepStart(String description) {
    echo "${this.STEP_MARKER} ${description}..."
}

void stepSuccess(String description) {
    echo "${this.SUCCESS_MARKER} ${description} - Successful"
}
