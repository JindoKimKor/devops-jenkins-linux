// src/utils/ShellParams.groovy
package src.utils

import groovy.transform.Canonical
import java.io.Serializable

/**
 * Data class (schema) for holding parameters of the Jenkins 'sh' step.
 * Keeps code concise by using the @Canonical annotation.
 */
@Canonical
class ShellParams implements Serializable {

    private static final long serialVersionUID = 1L

    // --- Required parameters ---
    String script
    String label

    // --- Optional parameters (with default values) ---
    Boolean returnStatus = false
    Boolean returnStdout = false
    Boolean returnStderr = false
    String encoding = null     // If null, uses Jenkins default
    String pwd = null          // If null, uses workspace root

    // Note: returnStatus/returnStdout/returnStderr should be mutually exclusive,
    // and code using this object (e.g., shellUtils.call) should validate this.

}
