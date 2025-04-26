// vars/shellScriptHelper.groovy

import src.utils.ShellParams

/**
 * Helper function that converts a Shell Script Params object into the Map format required by the sh step and validates it.
 */
private Map prepareShMap(ShellParams params) {
    // 1. Validate mutually exclusive return options
    def returnFlagsSet = [params.returnStatus, params.returnStdout, params.returnStderr].count { it == true }
    if (returnFlagsSet > 1) {
        error "[FATAL] sh options returnStatus, returnStdout, returnStderr are mutually exclusive. Only one can be true. Found ${returnFlagsSet} set to true in params for label: ${params.label}"
    }

    // 2. Create Map to pass to sh
    def map = params.getProperties()
    map.remove('class')
    map.remove('serialVersionUID')

    // 3. Remove return options that are false (to use sh defaults)
    //    (Note: since boolean defaults to false, only keep those explicitly set to true)
    if (!params.returnStatus) map.remove('returnStatus')
    if (!params.returnStdout) map.remove('returnStdout')
    if (!params.returnStderr) map.remove('returnStderr')

    // 4. Remove properties with null values
    return map.findAll { it.value != null }
}

// --- Internal helper functions now take Map as a parameter ---

private int executeShellAndCheckStatus(Map shMap) { // Parameter type changed to Map
    int status = -1
    try {
        echo '***************************************************************************'
        echo "➡️ Step '${shMap.label}' (Check Status)"
        status = sh(shMap) // Use prepared Map directly
    } catch (Exception e) {
        error "[FATAL] Exception during execution: ${shMap.label}. Error: ${e.message}"
    }
    // Status check logic
    if (status != 0) {
        error "❌ [FAIL] Command failed with status ${status}: ${shMap.label}"
    } else {
        echo "✅ [INFO] Command successful: ${shMap.label}"
    }
    return status
}

private String executeShellAndGetOutput(Map shMap) { // Parameter type changed to Map
    String output = null
    try {
        echo '***************************************************************************'
        echo "➡️ Step '${shMap.label}' (Get Output)"
        output = sh(shMap)?.trim() // Use prepared Map directly
    } catch (Exception e) {
        error "❌ [FATAL] Failed to execute or command failed: ${shMap.label}. Error: ${e.message}"
    }
    // Output validation logic
    if (!output) {
        echo "❌ [ERROR] Command succeeded but returned empty/null output: ${shMap.label}"
        error '❌ [FATAL] Failed to retrieve valid output (empty/null).'
    } else {
        echo "✅ [INFO] Command successful, got output: ${shMap.label}"
    }
    return output
}

private void executeShellAndLog(Map shMap) { // Parameter type changed to Map
    try {
        echo '***************************************************************************'
        echo "➡️ Step '${shMap.label ?: shMap.script}' (Log Output)"
        sh(shMap) // Use prepared Map directly
        echo "✅ [INFO] Command successful: ${shMap.label ?: shMap.script}"
    } catch (Exception e) {
        error "❌ [FATAL] Failed to execute command: ${shMap.label ?: shMap.script}. Error: ${e.message}"
    }
}

/**
 * Main entry point function for shellUtils. Accepts a ShellParams object.
 */
def call(ShellParams commandParams) { // Accepts a ShellParams object
    if (commandParams == null || !commandParams.script || !commandParams.label) {
        error "❌ [FATAL] ShellParams object with a non-null 'script' and 'label' is required."
    }

    // === Here, convert ShellParams object to Map and validate it (only once) ===
    Map shMap = prepareShMap(commandParams)

    // === Use the prepared Map to call the appropriate internal helper function ===
    // Dispatch logic still checks properties of the ShellParams object
    if (commandParams.returnStatus) {
        return executeShellAndCheckStatus(shMap) // Pass Map
    } else if (commandParams.returnStdout) {
        return executeShellAndGetOutput(shMap) // Pass Map
    } else if (commandParams.returnStderr) {
        // TODO: Need to implement stderr handling helper
        error '❌ [FATAL] returnStderr mode is not yet implemented in shellUtils.'
    } else {
        executeShellAndLog(shMap) // Pass Map
    }
}
