import resource.Status
import utils.ShellLibrary

def call() {
    script {
        logger.stageStart(env.STAGE_NAME)

        int createLintingResultsDirExitCode = shellScriptHelper(
            ShellLibrary.CreateLintingResultsDir,
            [
                "${env.REPORT_DIR}"])
        if (createLintingResultsDirExitCode != 0) {
            logger.stepError(
                "Failed to create linting results directory with exit code: ${createLintingResultsDirExitCode}")
        }

        int copyLintConfigExitCode = shellScriptHelper(
            ShellLibrary.CopyLintConfig,
            [
                "${env.WORKSPACE}",
                "${env.PROJECT_DIR}"])
        if (copyLintConfigExitCode != 0) {
            logger.stepError(
                "Failed to copy lint config with exit code: ${copyLintConfigExitCode}")
        }

        int lintUnityExitCode = shellScriptHelper(
            ShellLibrary.LintUnity,
            [
                "${env.WORKSPACE}",
                "${env.PROJECT_DIR}",
                "${env.REPORT_DIR}"])
        if (lintUnityExitCode != 0) {
            shellScriptHelper(
                ShellLibrary.ExecutePythonStatusReport,
                [
                    "${env.WORKSPACE}",
                    "${env.PROJECT_DIR}",
                    "${env.REPORT_DIR}",
                    'Fail',
                    "${env.PR_COMMIT}"])
        } else {
            shellScriptHelper(
                ShellLibrary.ExecutePythonStatusReport,
                [
                    "${env.WORKSPACE}",
                    "${env.PROJECT_DIR}",
                    "${env.REPORT_DIR}",
                    'Pass',
                    "${env.PR_COMMIT}"])
        }
        logger.stageEnd(env.STAGE_NAME)
    }
}

