// vars/shellScriptHelper.groovy
import resource.ShellScripts

/**
 * Helper function that converts a Shell Script Params object into the Map format required by the sh step and validates it.
 */
private Map validateShMap(Map paramsMap) {
    // 1. Basic null checks
    if (paramsMap == null) { logger.stepError('SHELL SCRIPT: Input map cannot be null.') }
    if (paramsMap.script == null) { logger.stepError('SHELL SCRIPT: Input map must contain a non-null script key.') }
    if (paramsMap.label == null) { logger.stepError('SHELL SCRIPT: Input map must contain a non-null label key.') }
    // Optional: Check for empty strings if desired
    if (!(paramsMap.script is String) || paramsMap.script.trim().empty()) {
        logger.stepError('SHELL SCRIPT: script cannot be empty.')
    }
    if (!(paramsMap.label is String) || paramsMap.label.trim().empty()) {
        logger.stepError('SHELL SCRIPT: label cannot be empty.')
    }

    // 2. Check for mutually exclusive return flags
    int returnFlagsSet = [
        (paramsMap.returnStatus as Boolean),
        (paramsMap.returnStdout as Boolean),
        (paramsMap.returnStderr as Boolean)
    ].count { flag -> flag == true }

    if (returnFlagsSet > 1) {
        logger.stepError("SHELL SCRIPT: Options returnStatus, returnStdout, returnStderr are mutually exclusive. Only one can be true. Found ${returnFlagsSet} set to true for label: ${paramsMap.label}")
    }
    // 3. Return the validated map
    return paramsMap
}

private int executeReturnStatusShellScript(Map shMap) {
    int status = -1
    try {
        logger.stepStart("SHELL SCRIPT: '${shMap.label}' (Check Status)")
        status = sh(shMap) // Use prepared Map directly
    } catch (Exception e) {
        logger.stepError("SHELL SCRIPT: Failed to execute or command failed: ${shMap.label}", e)
    }
    // Status check logic
    if (status != 0) {
        logger.stepError("SHELL SCRIPT: Command failed with status ${status}: ${shMap.label}")
    } else {
        logger.stepSuccess("SHELL SCRIPT: Command successful: ${shMap.label}")
    }
    return status
}

private String executeReturnStdoutShellScript(Map shMap) {
    String output = null
    try {
        logger.stepStart("SHELL SCRIPT: '${shMap.label}' (Get Output)")
        output = sh(shMap)?.trim() // Use prepared Map directly
    } catch (Exception e) {
        logger.stepError("SHELL SCRIPT: Failed to execute or command failed: ${shMap.label}", e)
    }
    // Output validation logic
    if (!output) {
        logger.stepFailed("SHELL SCRIPT: Command succeeded but returned empty/null output: ${shMap.label}")
        logger.stepError('SHELL SCRIPT: Failed to retrieve valid output (empty/null).')
    } else {
        logger.stepSuccess("SHELL SCRIPT: Command successful, got output: ${output}")
    }
    return output
}

private void executeReturnVoidShellScript(Map shMap) {
    try {
        logger.stepStart("SHELL SCRIPT: '${shMap.label ?: shMap.script}' (Log Output)")
        sh(shMap) // Use prepared Map directly
        logger.stepSuccess("SHELL SCRIPT: Command: ${shMap.label ?: shMap.script}")
    } catch (Exception e) {
        logger.stepError("SHELL SCRIPT: Failed to execute command: ${shMap.label ?: shMap.script}", e)
    }
}

def call(Closure shellScriptClosure, List args = []) {
    // Pass the elements of the list as individual arguments to the closure by using the spread operator (*args)
    Map shMap = shellScriptClosure(*args)
    Map validatedShMap = validateShMap(shMap)

    if (validatedShMap.returnStatus) {
        return executeReturnStatusShellScript(validatedShMap)
    } else if (validatedShMap.returnStdout) {
        return executeReturnStdoutShellScript(validatedShMap)
    } else if (validatedShMap.returnStderr) {
        // TODO: Need to implement stderr handling helper
        logger.stepError('SHELL SCRIPT: returnStderr mode is not yet implemented in shellUtils.')
    } else {
        executeReturnVoidShellScript(validatedShMap)
    }
}
