// vars/shellUtils.groovy

/**
 * Execute and handle sh(returnStatus: true) pattern
 * @param commandParams Map to pass to sh (should include script, label, and returnStatus: true)
 * @return 0 on success, non-zero exit code on failure (in case of failure, error is thrown)
 */
int executeShellAndCheckStatus(Map commandParams) {
    int status = -1

    try {
        echo '***************************************************************************'
        echo "➡️ Step '${commandParams.label}' (Check Status)"
        status = sh(commandParams)
    } catch (Exception e) {
        // Exception handling for sh execution itself
        error "[FATAL] Exception during execution: ${commandParams.label}. Error: ${e.message}"
    }

    // Verify status code after execution
    if (status != 0) {
        error "❌ [FAIL] Command failed with status ${status}: ${commandParams.label}"
    } else {
        echo "✅ [INFO] Command successful: ${commandParams.label}"
    }
    return status // Return 0 on success (on failure, error stops execution)
}

/**
 * Execute and handle sh(returnStdout: true) pattern
 * @param commandParams Map to pass to sh (should include script, label, and returnStdout: true)
 * @return Non-empty stdout string on success (error is thrown if it fails or output is empty)
 */
String executeShellAndGetOutput(Map commandParams) {
    String output = null
    try {
        echo '***************************************************************************'
        echo "➡️ Step '${commandParams.label}' (Get Output)"
        output = sh(commandParams)?.trim()
    } catch (Exception e) {
        error "❌ [FATAL] Failed to execute or command failed: ${commandParams.label}. Error: ${e.message}"
    }

    // Verify output after execution
    if (!output) { // Check for null or empty string
        echo "❌ [ERROR] Command succeeded but returned empty/null output: ${commandParams.label}"
        error '❌ [FATAL] Failed to retrieve valid output (empty/null).'
    } else {
        echo "✅ [INFO] Command successful, got output: ${commandParams.label}"
    }
    return output // Return valid output (if invalid, error stops execution)
}
