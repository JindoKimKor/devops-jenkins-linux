void stageStart(String stageName) {
    echo "===== STAGE Starting: [ ${stageName} ] ====="
}

void stageEnd(String stageName) {
    echo "===== STAGE Completed: [ ${stageName} ] ====="
}

void stepsGroupStart(String groupName) {
    echo "--- STEPS Starting Group: [ ${groupName} ] ---"
}

void stepsGroupEnd(String groupName) {
    echo "--- STEPS Completed Group: [ ${groupName} ] ---"
}

void stepStart(String description) {
    echo "➡️ Step Starting: [ ${description} ]..."
}

void stepProcessing(String description) {
    echo "🔄 Step Processing: [ ${description} ]"
}

void stepSuccess(String description) {
    echo "✅ Step Completed: [ ${description} ] - Successful"
}

void stepFailed(String description) {
    echo "❌ Step Failed: [ ${description} ] - Failed"
}

/**
 * Logs an error message with details from a Throwable and stops the pipeline.
 */
void stepError(String description, Throwable err) {
    error("🔥 Step Error: [ ${description} ] - Error: ${err.getMessage()}")
}

/**
 * Logs an error message (without Throwable details) and stops the pipeline.
 * Used for validation failures or other errors where no Exception is thrown.
 */
void stepError(String description) {
    error("🔥 Step Error: [ ${description} ]")
}
