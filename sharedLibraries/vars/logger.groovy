void stageStart(String stageName) {
    echo "===== STAGE Starting: [${stageName}] ====="
}

void stageEnd(String stageName) {
    echo "===== STAGE Completed: [${stageName}] ====="
}

void stepsGroupStart(String groupName) {
    echo "--- STEPS Starting Group: [${groupName}] ---"
}

void stepsGroupEnd(String groupName) {
    echo "--- STEPS Completed Group: [${groupName}] ---"
}

void stepStart(String description) {
    echo "➡️ ${description}..."
}

void stepSuccess(String description) {
    echo "✅ ${description} - Successful"
}

void stepFailed(String description) {
    echo "❌ ${description} - Failed"
}

void stepError(String description, Throwable err) {
    error("🔥 ${description} - Error: ${err.getMessage()}")
}

