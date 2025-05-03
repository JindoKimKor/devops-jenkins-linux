// vars/shellScriptHelper.groovy

import utils.ShellParams
import resource.ShellScripts

/**
 * Helper function that converts a Shell Script Params object into the Map format required by the sh step and validates it.
 */
private Map validateShMap(Map paramsMap) {
    // 1. Validate required parameters
    if (paramsMap == null || paramsMap.script == null || paramsMap.label == null) {
        logger.stepError("SHELL SCRIPT: Input map must not be null and must contain non-null values for 'script' and 'label' keys.")
    }

    // 2. Remove properties with null values
    return paramsMap
}

private int executeShellAndCheckStatus(Map shMap) {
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

private String executeShellAndGetOutput(Map shMap) {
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

private void executeShellAndLog(Map shMap) {
    try {
        logger.stepStart("SHELL SCRIPT: '${shMap.label ?: shMap.script}' (Log Output)")
        sh(shMap) // Use prepared Map directly
        logger.stepSuccess("SHELL SCRIPT: Command: ${shMap.label ?: shMap.script}")
    } catch (Exception e) {
        logger.stepError("SHELL SCRIPT: Failed to execute command: ${shMap.label ?: shMap.script}", e)
    }
}

private def dispatchExecuteShell(Map shMap) {
    Map validatedShMap = validateShMap(shMap)

    if (validatedShMap.returnStatus) {
        return executeShellAndCheckStatus(validatedShMap)
    } else if (validatedShMap.returnStdout) {
        return executeShellAndGetOutput(validatedShMap)
    } else if (validatedShMap.returnStderr) {
        // TODO: Need to implement stderr handling helper
        logger.stepError('SHELL SCRIPT: returnStderr mode is not yet implemented in shellUtils.')
    } else {
        executeShellAndLog(validatedShMap)
    }
}

def call(Map shMap) {
    return dispatchExecuteShell(shMap)
}
