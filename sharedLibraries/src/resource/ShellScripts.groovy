package resource

/**
 * Defines reusable shell script execution parameters as static final Maps.
 * Each Map represents the configuration for a specific shell command execution
 * via the shellScriptHelper library.
 *
 * == Map Schema ==
 *
 * When defining a new script map, the following keys should be used:
 *
 * === Required Keys ===
 * - script: (String) The shell command or script content to execute. Must not be null or empty.
 * - label:  (String) A descriptive label shown in Jenkins build logs for this step. Must not be null or empty.
 *
 * === Optional Recognized Keys ===
 * - returnStdout: (Boolean) If true, the standard output of the script is returned as a String.
 * Defaults to false. Mutually exclusive with returnStatus and returnStderr.
 * - returnStatus: (Boolean) If true, the exit status code of the script is returned as an Integer.
 * Defaults to false. Mutually exclusive with returnStdout and returnStderr.
 * - returnStderr: (Boolean) If true, the standard error output of the script is returned as a String.
 * Defaults to false. Mutually exclusive with returnStdout and returnStatus. (Note: Currently requires implementation in shellScriptHelper)
 * - encoding:     (String) The character encoding for the script execution (e.g., 'UTF-8').
 * If null or omitted, Jenkins' default encoding is used.
 * - pwd:          (String) The working directory (relative to the workspace root) where the script should run.
 * If null or omitted, the workspace root is used.
 *
 * === Constraints ===
 * - Only one of 'returnStdout', 'returnStatus', or 'returnStderr' can be set to true for a single execution.
 * The helper library (`shellScriptHelper`) should enforce this.
 */

class ShellScripts {

    static final Closure PRINT_JENKINS_ENV = {
        [
            script: 'env',
            label: 'Print Jenkins Environment Variables',
            returnStdout: true
        ]
    }

    static final Closure GIT_FETCH_BRANCH = { String branchName ->
        [
            script: "git fetch origin ${branchName}",
            label: "Fetch Origin ${branchName}",
        ]
    }
    // This ShellScript will be deprecated in the future, because of the Jenkins 'fileExists' function
    static final Closure FIND_PROJECT_DIRECTORY = { String workingDir, String projectType ->
        [
            script: "/usr/bin/find \"${workingDir}\" -type d -name ${projectType}",
            label: "Check if project directory '${projectType}' exists in '${workingDir}'",
            returnStatus: true
        ]
    }

    static final Closure GIT_CLONE_REPOSITORY = { String gitUrl, String projectDir ->
        [
            script: "git clone ${gitUrl} ${projectDir}",
            label: "Clone repository ${gitUrl} into ${projectDir}"
        ]
    }
    static final Closure GIT_SHOW_CURRENT_BRANCH = { String projectDir ->
        [
            script: 'git branch --show-current',
            label: 'Show current Git branch name',
            pwd: projectDir,
            returnStdout: true
        ]
    }

    /**
     * Purpose: Cleanup potential stale `.git/index.lock` to prevent blocking subsequent Git commands.
     * Action:  Runs `rm -f .git/index.lock`. Handles cleanup if a previous Git operation crashed or was interrupted.
     */
    static final Closure GIT_REMOVE_INDEX_LOCK = {
        [
            script: 'rm -f .git/index.lock',
            label: 'Remove .git/index.lock if it exists'
        ]
    }

}
