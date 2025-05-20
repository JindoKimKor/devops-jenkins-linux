void stageStart(String stageName) {
    echo '--------------------------------\n' +
         "   STAGE START: ${stageName}\n" +
         '--------------------------------'
}

void stageEnd(String stageName) {
    echo '--------------------------------\n' +
         "   STAGE END: ${stageName}\n" +
         '--------------------------------'
}

void stepsGroupStart(String groupName) {
    echo "🧱\n🧱 === ${groupName} ===\n🧱"
}

void stepsGroupEnd(String groupName) {
    echo "🧱 === End of ${groupName} ==="
}

void stepStart(String description) {
    echo "➡️ STEP Start: ${description}"
}

void stepShellExecutedResult(String description) {
    echo "✅ STEP Executed: ${description}"
}

void stepShellExecutedResultStdout(String description) {
    echo "📤 STEP Output ${description}"
}

void stepShellExecutedResultStatusSuccess(int exitCode) {
    echo "✅ STEP Exit Status: ${exitCode}"
}

void stepShellExecutedResultStatusFailed(int exitCode) {
    echo "❌ STEP Exit Status: ${exitCode}"
}

void stepInfo(String description) {
    echo "🗒️ STEP Info: ${description}"
}

void stepAttention(String description) {
    echo "❗ STEP Attention: ${description}"
}

void stepProcessing(String description) {
    echo "🏃 STEP Processing: ${description}"
}

void stepSuccess(String description) {
    echo "✅ STEP Completed: ${description}"
}

void stepWarning(String description) {
    echo "⚠️ STEP Warning: ${description}"
}

void stepFailed(String description) {
    echo "❌ STEP Failed: ${description}"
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
    error("🔥 STEP Error: \n[ ${description} ] - Error: ${err.getMessage()} (See console log for full stack trace)")
}

/**
 * Logs an error message (without Throwable details) and stops the pipeline.
 * Used for validation failures or other errors where no Exception is thrown.
 */
void stepError(String description) {
    error("🔥 STEP Error: \n[ ${description} ]")
}
