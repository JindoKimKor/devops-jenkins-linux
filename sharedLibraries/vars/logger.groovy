final String STAGE_MARKER = '===== STAGE'
final String STEPS_MARKER = '--- STEPS'
final String STEP_MARKER = '➡️'
final String SUCCESS_MARKER = '✅'
final String FAILURE_MARKER = '❌'
final String ERROR_MARKER = '🔥'
final String INFO_MARKER = 'ℹ️'

void stageStart(String stageName) {
    echo "${STAGE_MARKER} Starting: [${stageName}] ${STAGE_MARKER}"
}

void stepsGroupStart(String groupName) {
    echo "${STEPS_MARKER} Starting Group: [${groupName}] ${STEPS_MARKER}"
}

void stepStart(String description) {
    echo "${STEP_MARKER} ${description}..."
}

void stepSuccess(String description) {
    echo "${SUCCESS_MARKER} ${description} - Successful"
}
