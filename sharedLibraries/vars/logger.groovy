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
    echo "➡️ Step Starting: \n[ ${description} ]..."
}

void stepShellExecutedResult(String description) {
    echo "💡 Step Shell Executed Result: \n[ ${description} ]"
}

void stepInfo(String description) {
    echo "💬 Step Info: \n[ ${description} ]"
}

void stepProcessing(String description) {
    echo "🏃 Step Processing: \n[ ${description} ]"
}

void stepSuccess(String description) {
    echo "✅ Step Completed: \n[ ${description} ]"
}

void stepWarning(String description) {
    echo "⚠️ Step Warning: \n[ ${description} ]"
}

void stepFailed(String description) {
    echo "❌ Step Failed: \n[ ${description} ]"
}

/**
 * Logs an error message with details from a Throwable and stops the pipeline.
 */
void stepError(String description, Throwable err) {
    StringWriter sw = new StringWriter()
    PrintWriter pw = new PrintWriter(sw)
    err.printStackTrace(pw)
    String stackTrace = sw.toString()
    println "🔥🔥🔥 Full Stack Trace for Error \n[${description}]\n${stackTrace}"
    error("🔥 Step Error: \n[ ${description} ] - Error: ${err.getMessage()} (See console log for full stack trace)")
}

/**
 * Logs an error message (without Throwable details) and stops the pipeline.
 * Used for validation failures or other errors where no Exception is thrown.
 */
void stepError(String description) {
    error("🔥 Step Error: \n[ ${description} ]")
}
