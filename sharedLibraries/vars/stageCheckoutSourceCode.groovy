def call() {
    script {
        logger.stageStart(env.STAGE_NAME)

        logger.stageEnd(env.STAGE_NAME)
    }
}
