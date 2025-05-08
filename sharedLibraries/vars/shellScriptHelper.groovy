// vars/shellScriptHelper.groovy

/**
 * Helper function that converts a Shell Script Params object into the Map format required by the sh step and validates it.
 */
private Map validateShMap(Map paramsMap) {
    // 1. Basic null checks
    if (paramsMap == null) { logger.stepError('Input map cannot be null.') }
    if (paramsMap.script == null) { logger.stepError('Input map must contain a non-null script key.') }
    if (paramsMap.label == null) { logger.stepError('Input map must contain a non-null label key.') }
    if (!(paramsMap.script instanceof CharSequence) || paramsMap.script.toString().trim().isEmpty()) {
        logger.stepError('Script must be a non-empty String or GString.')
    }
    if (!(paramsMap.label instanceof CharSequence) || paramsMap.label.toString().trim().isEmpty()) {
        logger.stepError('Label must be a non-empty String or GString.')
    }

    // 2. Check for mutually exclusive return flags
    int returnFlagsSet = [
        (paramsMap.returnStatus as Boolean),
        (paramsMap.returnStdout as Boolean),
        (paramsMap.returnStderr as Boolean)
    ].count { flag -> flag == true }

    if (returnFlagsSet > 1) {
        logger.stepError("""
            Options 'returnStatus', 'returnStdout', 'returnStderr' are mutually exclusive.
            Only one can be true. Found ${returnFlagsSet} set to true for ${paramsMap}
        """)
    }

    // 3. Add the '[ShellScript]' prefix to the label
    paramsMap.label = "[ShellScript] ${paramsMap.label}"
    // 4. Return the validated map
    return paramsMap
}

private int executeReturnStatus(Map shMap) {
    int status = -1
    try {
        status = sh(shMap)
    } catch (Exception e) {
        logger.stepError("Error during execution: ${shMap.script}", e)
    }
    // Status check logic
    if (status != 0) {
        logger.stepWarning("Failed with status ${status}: ${shMap.script}")
    } else {
        logger.stepShellExecutedResult(
            """
            Successful Executed: ${shMap.script}
            Exit code: ${status}
            """.stripIndent()
        )
    }
    return status
}

private String executeReturnStdout(Map shMap) {
    String output = null
    try {
        output = sh(shMap)?.trim()
    } catch (Exception e) {
        logger.stepError("Error during execution: ${shMap.script}", e)
    }
    // Output validation logic
    if (!output) {
        logger.stepWarning("Failed to retrieve valid output (empty/null): ${shMap.script}")
    } else {
        logger.stepShellExecutedResult(
            """
            Script: ${shMap.script}
            Label: ${shMap.label}
            Script output:
            ${output}
            """.stripIndent()
        )
    }
    return output
}

private void executeReturnVoid(Map shMap) {
    try {
        sh(shMap)
        logger.stepShellExecutedResult(
            """
            Successful Executed: ${shMap.script}
            """.stripIndent()
        )
    } catch (Exception e) {
        logger.stepError("Error during execution: ${shMap.script}", e)
    }
}

def call(Closure shellScriptClosure, List args = []) {
    try {
        // Pass the elements of the list as individual arguments to the closure by using the spread operator (*args)
        Map shMap = shellScriptClosure(*args)
        Map validatedShMap = validateShMap(shMap)
        logger.stepStart("'${validatedShMap.script}' '${validatedShMap.label}' (Execute)")

        if (validatedShMap.returnStatus) {
            return executeReturnStatus(validatedShMap)
        } else if (validatedShMap.returnStdout) {
            return executeReturnStdout(validatedShMap)
        } else if (validatedShMap.returnStderr) {
            // TODO: Need to implement stderr handling helper
            logger.stepError('returnStderr mode is not yet implemented.')
        } else {
            executeReturnVoid(validatedShMap)
        }
    } catch (Exception e) {
        logger.stepError("Error during execution: ${shellScriptClosure.script}", e)
    }
}
