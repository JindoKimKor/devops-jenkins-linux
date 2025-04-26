// src/utils/ShellParams.groovy
package utils

import java.io.Serializable

/**
 * Data class (schema) for holding parameters of the Jenkins 'sh' step.
 */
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
    // and code using this object (e.g., shellScriptHelper) should validate this.

    ShellParams(Map args) {
        this.script = args.script
        this.label = args.label
        // Optional fields: if the key exists in args, use its value, otherwise maintain default value
        if (args.containsKey('returnStatus')) this.returnStatus = args.returnStatus
        if (args.containsKey('returnStdout')) this.returnStdout = args.returnStdout
        if (args.containsKey('returnStderr')) this.returnStderr = args.returnStderr
        if (args.containsKey('encoding')) this.encoding = args.encoding
        if (args.containsKey('pwd')) this.pwd = args.pwd

        // Required parameter validation
        if (this.script == null || this.label == null) {
            throw new IllegalArgumentException('Script and label are required parameters for ShellParams')
        }
    }

}
