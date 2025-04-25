def call() {
    script {
        env.FULL_COMMIT_HASH = ''
        env.TICKET_NUMBER = ''
        env.FOLDER_NAME = ''
        
        String prBranchGitFetchCmd = "git fetch origin ${PR_BRANCH}"


        echo "▶️ Stage '${env.STAGE_NAME}' Starting ------------------------------------------------------------"



        sh(script: prBranchGitFetchCmd, returnStatus: true)
    }
}
