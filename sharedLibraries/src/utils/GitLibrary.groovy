package utils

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

class GitLibrary {

    static final Closure FetchOriginReturnStatus = {
        [
            script: 'git fetch origin',
            label: 'Fetch all remote branches from origin',
            returnStatus: true
        ]
    }

    static final Closure FetchOriginReturnStdout = {
        [
            script: 'git fetch origin 2>&1',
            label: 'Fetch all remote branches from origin',
            returnStdout: true
        ]
    }

    static final Closure FetchOriginBranchReturnStatus = { String branchName ->
        [
            script: "git fetch origin ${branchName}",
            label: "Fetch remote branch '${branchName}' from origin",
            returnStatus: true
        ]
    }

    static final Closure FetchOriginBranchReturnStdout = { String branchName ->
        [
            script: "git fetch origin ${branchName} 2>&1",
            label: "Fetch remote branch '${branchName}' from origin",
            returnStdout: true
        ]
    }

    static final Closure GetRemoteBranchHash = { String branchName ->
        [
            script: "git rev-parse origin/${branchName}",
            label: "Get remote branch '${branchName}' hash from origin",
            returnStdout: true
        ]
    }

    static final Closure CloneRepository = { String gitUrl, String projectDir ->
        [
            script: "git clone ${gitUrl} ${projectDir}",
            label: "Clone Git repository from ${gitUrl} into ${projectDir}"
        ]
    }

    /**
     * Purpose: Attempt to get the current Git branch name, including stderr output if it fails.
     *
     * Behavior:
     *   - On success: returns branch name (e.g. "main")
     *   - On detached HEAD: returns an empty string ""
     *   - On error (e.g., no .git): returns `fatal: ...` in output (captured from stderr)
     *
     * Developer-intended use:
     *   Use `returnStdout: true` to capture both stdout and stderr together for parsing or debugging
     *
     * Action: Runs `git branch --show-current 2>&1`
     */
    static final Closure ShowCurrentBranch = {
        [
            script: 'git branch --show-current 2>&1',
            label: 'Get current Git branch with full output (stdout + stderr)',
            returnStdout: true
        ]
    }

    /**
     * Purpose: Check the current working directory and staging area for any modifications
     *          compared to the latest commit (HEAD), in a script-friendly format.
     *
     * Affects:
     *   ✅ index (staging area) → inspected
     *   ✅ working directory → inspected
     *   ✅ untracked files → detected (with `??`)
     *   ✅ ignored files → detected (with `!!`)
     *
     * Output:
     *   - Each line is a two-character status code followed by the filename.
     *   - Codes include:
     *       M  → Modified
     *       A  → Added
     *       D  → Deleted
     *       ?? → Untracked
     *       !! → Ignored (i.e., listed in .gitignore)
     *
     * Format:
     *   - Output is minimal and machine-parsable (no headers or colors).
     *   - Used for scripting and decision-making in CI/CD pipelines.
     *
     * Example Output:
     *   " M file1.txt\n?? newfile.tmp\n!! node_modules/"
     *
     * Action: Runs `git status --porcelain`
     */
    static final Closure StatusPorcelain = {
        [
            script: 'git status --porcelain 2>&1',
            label: 'Get working directory and index changes in porcelain format',
            returnStdout: true
        ]
    }

    /**
     * Purpose: Cleanup potential stale `.git/index.lock` to prevent blocking subsequent Git commands.
     * Action:  Runs `rm -f .git/index.lock`. Handles cleanup if a previous Git operation crashed or was interrupted.
     */
    static final Closure RemoveIndexLock = {
        [
            script: 'rm -f .git/index.lock',
            label: 'Clean up stale .git/index.lock file if present'
        ]
    }

    /**
     * Purpose: Forcefully restore both the **working directory** and the **staging area (index)**
     *          to match the latest commit (HEAD), discarding all local changes.
     *
     * Affects:
     *   ✅ index (staging area) → fully reset to HEAD
     *   ✅ working directory → overwritten to match HEAD
     *   ❌ untracked files → NOT affected
     *   ❌ ignored files (.gitignore) → NOT affected
     *
     * Equivalent Command:
     *   git reset --hard
     *
     * Comparison to other reset modes:
     *   - `--soft`   → keeps both working directory & index, only moves HEAD
     *   - `--mixed`  → resets index (unstages), keeps working directory changes
     *   - `--hard`   → resets both index and working directory (most destructive)
     *   - `--merge`  → like hard but preserves uncommitted merge changes
     *   - `--keep`   → like hard but aborts if working directory has changes
     *
     * Use Case:
     *   - Clean up dirty repository in CI/CD
     *   - Recover from broken or conflicting working states
     *
     * Warning:
     *   🚨 This is a destructive operation — ALL local **tracked** changes (both staged & unstaged)
     *       will be permanently lost and cannot be recovered unless you have backups or use `reflog`
     *
     * Action: Runs `git reset --hard`
     */
    static final Closure ResetHard = {
        [
            script: 'git reset --hard',
            label: 'Reset index and working directory to match HEAD (staged + unstaged)',
            returnStdout: true
        ]
    }

    /**
     * Purpose: Remove all **untracked files and directories** from the working directory,
     *          leaving only files that are tracked by Git.
     *
     * Affects:
     *   ❌ index (staging area) → not affected
     *   ❌ tracked files → not affected
     *   ✅ untracked files → deleted (files not under version control)
     *   ✅ untracked directories → deleted
     *   ❌ ignored files (listed in .gitignore) → not affected
     *
     * Equivalent to:
     *   git clean -fd
     *
     * Use Case:
     *   - Safe cleanup in CI/CD environments
     *   - Use after checking for `??` entries from `git status --porcelain`
     *
     * Example:
     *   Suppose `git status --porcelain` shows:
     *     ?? temp.txt
     *     ?? logs/debug/
     *
     *   This command will remove both `temp.txt` and `logs/debug/`,
     *   but **will not** touch `.gitignored` paths like `node_modules/` or `build/`
     *
     * Warning:
     *   - This is a destructive operation — untracked files are **permanently deleted**
     *   - Use `git clean -fdx` if you also want to delete `.gitignore`-ed files (**not recommended** by default)
     *
     * Action: Runs `git clean -fd`
     */
    static final Closure CleanUntracked = {
        [
            script: 'git clean -fd',
            label: 'Remove all untracked files and directories',
            returnStdout: true
        ]
    }

    /**
     * Purpose: Revert all **unstaged changes** in the working directory
     *          to match the latest commit (HEAD), **without affecting the index (staging area)**.
     *
     * Affects:
     *   ✅ working directory → restored (unstaged changes discarded)
     *   ❌ index (staging area) → NOT affected
     *   ❌ untracked files → NOT affected
     *   ❌ ignored files → NOT affected
     *
     * Equivalent to:
     *   git restore .
     *
     * Use Case:
     *   - When you want to discard **unstaged edits** but keep staged changes intact
     *   - Softer alternative to `git reset --hard`
     *
     * Example:
     *   - You edited `file.txt` but haven’t staged it yet (`git add` not run)
     *   - Running `git restore .` will discard those edits
     *   - If `file2.cs` is already staged, it will remain unchanged
     *
     * Warning:
     *   - Does **not touch untracked files** (use `git clean -fd` separately)
     *   - Does **not restore staged changes** (use `git reset` or `git restore --staged` for that)
     *
     * Action: Runs `git restore .`
     */
    static final Closure RestoreWorkingDirectory = {
        [
            script: 'git restore .',
            label: 'Restore working directory to match HEAD (unstaged only)',
            returnStdout: true
        ]
    }

    /**
     * Purpose: Switch to the specified branch and update HEAD to point to it.
     *
     * Affects:
     *   ✅ HEAD → updated to the target branch
     *   ✅ working directory → updated to match target branch (with file changes)
     *   ✅ index (staging area) → also updated
     *   ⚠️ Local modifications → may prevent checkout if they would be overwritten
     *
     * Warning:
     *   - Uncommitted changes (staged or unstaged) in tracked files may block checkout
     *   - Untracked files usually remain, but may also block checkout if a file of the same name exists in the target branch
     *
     * Action:  Runs `git checkout <branchName>`
     */
    static final Closure CheckoutBranch = { String branchName ->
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
    static final Closure ResetHardOriginBranch = { String branchName ->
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
    static final Closure Pull = {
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
    static final Closure GetOriginDefaultBranch = {
        [
            script: '''
            git remote show origin | \\
            grep 'HEAD branch' | \\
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
    static final Closure CheckOriginBranchExists = { String branchName ->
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
    static final Closure CheckBranchExists = { String targetBranch ->
        [
            script: """
            git show-ref --verify --quiet refs/heads/${targetBranch} || \\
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
    static final Closure CheckUpToDateWithRemote = { String branchName ->
        [
            script: """
            git fetch origin ${branchName} && [ \$(git rev-parse HEAD) = \$(git rev-parse origin/${branchName}) ]
            """.stripIndent().trim(),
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
    static final Closure CheckIsRemoteBranchAncestor = { String remoteBranchName ->
        [
            script: """
            git merge-base --is-ancestor origin/${remoteBranchName} @
            """.stripIndent().trim(),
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
    static final Closure MergeOriginBranch = { String branchToMerge ->
        [
            script: "git merge origin/${branchToMerge}",
            label: "Merge remote branch 'origin/${branchToMerge}' into current HEAD",
            returnStatus: true
        ]
    }

    /**
     * Purpose: List files that are **tracked by Git LFS**, but **not yet staged or committed in Git**.
     *
     * These are LFS-managed files with status `-` from `git lfs ls-files`, which means:
     *   - They are present locally
     *   - They are referenced in `.gitattributes` as LFS files
     *   - But they have not been added via `git add` yet (i.e., not in Git index)
     *
     * Affects:
     *   ✅ LFS tracked files → inspected (via `git lfs ls-files`)
     *   ❌ Normal Git tracked/untracked files → not inspected
     *
     * Use Case:
     *   - Especially useful in **cross-platform teams** (e.g., Windows ↔ Linux)
     *   - Case-insensitive OS (Windows) may allow filenames like `File.ABC`
     *   - Meanwhile, `.gitattributes` may expect `*.abc`, leading to mismatches
     *   - This results in files that are LFS-tracked by pattern but silently **not added to Git**
     *
     * Example:
     *   - `.gitattributes` → `*.fbx filter=lfs diff=lfs merge=lfs -text`
     *   - `model.FBX` exists on disk (Windows) and is treated as matched
     *   - But Git on Linux (case-sensitive) doesn’t match it to `*.fbx`
     *   - So `git lfs ls-files` shows it as `- model.FBX`, indicating **missing from Git index**
     *
     * Equivalent to:
     *   git lfs ls-files | awk '$2 == "-" {print $3}'
     *
     * Action: Prepares shell script to list LFS files missing from Git index
     */
    static final Closure LfsFilesMissingFromGitIndex = {
        [
            script: '''
            git lfs ls-files | \\
            awk '$2 == "-" {print $3}'
            '''.stripIndent().trim(),
            label: 'List Git LFS files that are missing from Git index',
            returnStdout: true
        ]
    }

    /**
     * Purpose: Ensure all Git LFS files referenced in the repository are properly fetched
     *          from the remote LFS store and checked out (i.e., materialized) into the working directory.
     *
     * This resolves the issue where Git LFS files exist as lightweight pointer files (e.g., 128-byte SHA pointers)
     * instead of full binary content — which can happen after clone or checkout.
     *
     * Action:
     *   - Runs `git lfs fetch && git lfs checkout 2>&1`
     *   - `fetch`: Downloads required LFS objects from the LFS server
     *   - `checkout`: Replaces pointer files in working directory with actual content
     *
     * Use Case:
     *   - After switching branches that contain new or updated LFS files
     *   - After detecting LFS files that are missing from Git index (`-` status)
     *   - After a fresh clone where Git has pointers but LFS content isn’t present yet
     *
     * Equivalent to:
     *   git lfs fetch && git lfs checkout 2>&1
     *
     * Notes:
     *   - (Deprecated) `2>&1` is used to merge stderr into stdout for full log visibility
     *   - (Deprecated) `returnStdout` allows the script to capture logs and display them programmatically
     *   - Use `returnStatus` instead to focus on success/failure of the operation
     */
    static final Closure LfsFetchAndCheckout = {
        [
            script: 'git lfs fetch && git lfs checkout 2>&1',
            label: 'Fetch and checkout Git LFS content into working directory',
            returnStatus: true
        ]
    }

}
