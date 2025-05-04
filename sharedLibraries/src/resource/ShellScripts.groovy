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
 * Defaults to false. Mutually exclusive with returnStdout and returnStatus.
 * - encoding:     (String) The character encoding for the script execution (e.g., 'UTF-8').
 * If null or omitted, Jenkins' default encoding is used.
 *
 * === Constraints ===
 * - Only one of 'returnStdout', 'returnStatus', or 'returnStderr' can be set to true for a single execution.
 * The helper library (`shellScriptHelper`) should enforce this.
 *
 * If You'd like to see more details about the sh step, please visit:
 * https://www.jenkins.io/doc/pipeline/steps/workflow-durable-task-step/#sh-shell-script
 */

class ShellScripts {

    static final Closure PRINT_JENKINS_ENV = {
        [
            script: 'env',
            label: 'Print all Jenkins environment variables',
            returnStdout: true
        ]
    }
    static final Closure GIT_FETCH_ORIGIN = {
        [
            script: 'git fetch origin',
            label: 'Fetch all remote branches from origin',
        ]
    }
    static final Closure GIT_FETCH_BRANCH = { String branchName ->
        [
            script: "git fetch origin ${branchName}",
            label: "Fetch remote branch '${branchName}' from origin",
        ]
    }

    // This ShellScript will be deprecated in the future, because of the Jenkins 'fileExists' function
    static final Closure FIND_PROJECT_DIRECTORY = { String workingDir, String projectType ->
        [
            script: "/usr/bin/find \"${workingDir}\" -type d -name ${projectType}",
            label: "Search for '${projectType}' directory in '${workingDir}'",
            returnStatus: true
        ]
    }

    static final Closure GIT_CLONE_REPOSITORY = { String gitUrl, String projectDir ->
        [
            script: "git clone ${gitUrl} ${projectDir}",
            label: "Clone Git repository from ${gitUrl} into ${projectDir}"
        ]
    }

    static final Closure GIT_SHOW_CURRENT_BRANCH = {
        [
            script: 'git branch --show-current',
            label: 'Display name of the currently checked-out Git branch',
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
            label: 'Clean up stale .git/index.lock file if present'
        ]
    }

    /**
     * Purpose: Discard all local changes (staged and unstaged) and reset to HEAD.
     * Warning: This is a destructive operation for local modifications.
     * Action:  Runs `git reset --hard`.
     */
    static final Closure GIT_RESET_HARD_HEAD = {
        [
            script: 'git reset --hard',
            label: 'Discard local changes and reset to HEAD (git reset --hard)',
            returnStdout: true
        ]
    }

    /**
     * Purpose: Remove all untracked files and directories.
     * Warning: This is a destructive operation for non-Git tracked files.
     * Action:  Runs `git clean -fd`.
     */
    static final Closure GIT_CLEAN_UNTRACKED = {
        [
            script: 'git clean -fd',
            label: 'Remove untracked files and directories (git clean -fd)',
            returnStdout: true
        ]
    }

    /**
     * Purpose: Checkout a specific branch.
     * Action:  Runs `git checkout <branchName>`.
     */
    static final Closure GIT_CHECKOUT_BRANCH = { String branchName ->
        [
            script: "git checkout ${branchName}",
            label: "Checkout branch '${branchName}'",
            returnStdout: true
        ]
    }

    /**
     * Purpose: Reset the local branch to match the remote branch.
     * Action:  Runs `git reset --hard origin/<branchName>`.
     */
    static final Closure GIT_RESET_HARD_ORIGIN_BRANCH = { String branchName ->
        [
            script: "git reset --hard origin/${branchName}",
            label: "Reset local branch '${branchName}' to match remote (git reset --hard origin/${branchName})",
            returnStdout: true
        ]
    }

    /**
     * Purpose: Pull the latest changes from the remote repository.
     * Action:  Runs `git pull` to fetch and merge changes from the remote branch.
     */
    static final Closure GIT_PULL = {
        [
            script: 'git pull',
            label: 'Pull latest changes from remote repository',
            returnStdout: true
        ]
    }

    /**
     * Purpose: Determine the default branch name (e.g., 'main', 'master') for the 'origin' remote.
     * Action:  Parses the output of `git remote show origin` using grep and awk.
     * Returns: The default branch name as a String (stdout).
     */
    static final Closure GIT_GET_ORIGIN_DEFAULT_BRANCH = {
        [
            script: '''\
                git remote show origin | \
                grep 'HEAD branch' | \
                awk '{print $NF}'
            '''.stripIndent().trim(),
            label: "Get default branch name for 'origin' remote",
            returnStdout: true
        ]
    }

    /**
     * Purpose: Check specifically if a branch exists on the 'origin' remote repository.
     * Action:  Runs `git show-ref --verify --quiet refs/remotes/origin/<branchName>`.
     * Returns: Exit status (0 if the remote branch ref exists, non-zero otherwise).
     */
    static final Closure GIT_CHECK_ORIGIN_BRANCH_EXISTS = { String branchName ->
        [
            script: "git show-ref --verify --quiet refs/remotes/origin/${branchName}",
            label: "Check if remote branch 'origin/${branchName}' exists",
            returnStatus: true
        ]
    }

    /**
     * Purpose: Check if a branch exists locally or on the 'origin' remote.
     * Action:  Runs `git show-ref --verify --quiet` for both local and remote refs.
     * Returns: Exit status (0 if found in either location, non-zero otherwise).
     */
    static final Closure GIT_CHECK_BRANCH_EXISTS = { String targetBranch ->
        [
            script: """\
                git show-ref --verify --quiet refs/heads/${targetBranch} || \
                git show-ref --verify --quiet refs/remotes/origin/${targetBranch}
            """.stripIndent().trim(),
            label: "Check if branch '${targetBranch}' exists locally or on origin",
            returnStatus: true
        ]
    }

    /**
     * Purpose: Verify if the currently checked-out commit (HEAD) is identical to the tip
     * of the specified remote branch on 'origin', after fetching updates for that branch.
     * Action:  Executes `git fetch origin <branchName>` then compares the SHA-1 hash of `HEAD` and
     * `origin/<branchName>`. Succeeds (exit status 0) only if they point to the same commit.
     * Returns: Exit status (0 if fetch succeeded AND commits match, non-zero otherwise).
     * @param branchName The name of the branch to compare against its counterpart on the 'origin' remote.
     */
    static final Closure GIT_CHECK_UP_TO_DATE_WITH_REMOTE = { String branchName ->
        [
            script: "git fetch origin ${branchName} && [ \$(git rev-parse HEAD) = \$(git rev-parse origin/${branchName}) ]",
            label: "Verify local HEAD commit matches origin/${branchName}",
            returnStatus: true
        ]
    }

    /**
     * Purpose: Prepare 'sh' step arguments to verify if the current HEAD incorporates all history from 
     * the specified remote branch (origin/<remoteBranchName>), effectively checking if HEAD 
     * is 'up-to-date' relative to that remote branch.
     * Action:  Check if a remote branch is an ancestor of the current HEAD.
     * Returns: Exit status (0 means the remote branch IS an ancestor of HEAD).
     */
    static final Closure GIT_CHECK_IS_REMOTE_BRANCH_ANCESTOR = { String remoteBranchName ->
        [
            script: "git merge-base --is-ancestor origin/${remoteBranchName} @",
            label: "Check if remote branch 'origin/${remoteBranchName}' is ancestor of current HEAD",
            returnStatus: true
        ]
    }

    /**
     * Purpose: Prepares arguments for the 'sh' step to merge the specified remote branch (origin/<branchToMerge>)
     * into the current HEAD.
     * Action:  Defines the script to execute the `git merge origin/<branchToMerge>` command.
     * Usage:   The returned Map must be passed to the 'sh' step. The caller must check the
     * **exit status code** to determine merge success (0) or failure/conflict (non-zero).
     */
    static final Closure GIT_MERGE_ORIGIN_BRANCH = { String branchToMerge ->
        [
            script: "git merge origin/${branchToMerge}",
            label: "Merge remote branch 'origin/${branchToMerge}' into current HEAD",
            returnStatus: true
        ]
    }

    /**
    * Purpose: Prepare arguments to list LFS files that are present locally but not yet tracked by Git (status '-').
    * This helps identify files potentially missed by `git add`, often due to case-insensitivity discrepancies
    * between filenames and `.gitattributes` patterns (e.g., 'File.ABC' on Windows vs. '*.abc' pattern/Linux).
    * Particularly useful in mixed Windows/Linux environments.
    * Action:  Prepare arguments for the 'sh' step to retrieve a list of files managed by Git LFS
    * but not yet tracked by Git (untracked).
    */
    static final Closure GIT_LFS_LIST_UNTRACKED_FILES = {
        [
            script: '''git lfs ls-files | awk '$2 == "-" {print $3}' ''',
            label: 'List untracked Git LFS files',
            returnStdout: true
        ]
    }

    /**
    * Purpose: Ensure Git LFS file content is downloaded from the remote LFS store and
    * correctly populated (checked out) into the local working directory, replacing any pointer files.
    * Action:  Defines the script to run `git lfs fetch && git lfs checkout`. The `&&` ensures checkout
    * only runs if the fetch is successful.
    */
    static final Closure GIT_LFS_FETCH_AND_CHECKOUT = {
        [
            script: '''git lfs fetch && git lfs checkout''',
            label: 'Fetch and checkout Git LFS content',
            returnStatus: true
        ]
    }
}
