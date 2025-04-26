private static final String STAGE_MARKER = '===== STAGE'
private static final String STEPS_MARKER = '--- STEPS'
private static final String STEP_MARKER = '➡️'
private static final String SUCCESS_MARKER = '✅'
private static final String FAILURE_MARKER = '❌' // 핸들링된 실패용 (echo 사용)
private static final String ERROR_MARKER = '🔥'   // 예외/오류 발생용 (error 사용)
private static final String INFO_MARKER = 'ℹ️'

void stageStart(String stageName) {
    echo "${STAGE_MARKER} Starting: [${stageName}] ${STAGE_MARKER}"
}

void stepsGroupStart(String groupName) {
    echo "${STEPS_MARKER} Starting Group: [${groupName}] ${STEPS_MARKER}"
}

void stepStart(String description) {
    echo "${STEP_MARKER} ${description}..."
}

def stepSuccess(String description) {
    echo "${SUCCESS_MARKER} ${description} - Successful"
}
