final Map MARKERS = [
    STAGE: '===== STAGE',
    STEPS: '--- STEPS',
    STEP: '➡️',
    SUCCESS: '✅',
    FAILURE: '❌',
    ERROR: '🔥',
    INFO: 'ℹ️'
]

void stageStart(String stageName) {
    echo "${MARKERS.STAGE} Starting: [${stageName}] ${MARKERS.STAGE}"
}

// void stepsGroupStart(String groupName) {
//     echo "${this.STEPS_MARKER} Starting Group: [${groupName}] ${this.STEPS_MARKER}"
// }

// void stepStart(String description) {
//     echo "${this.STEP_MARKER} ${description}..."
// }

// void stepSuccess(String description) {
//     echo "${this.SUCCESS_MARKER} ${description} - Successful"
// }
