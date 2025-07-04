import resource.Status
import utils.ShellLibrary

def sonarqubeScanner(String purpose = '') {
    logger.stepsGroupStart('SonarQube Scanner')
    // To check sonarqube analysis parameters, please refer https://docs.sonarsource.com/sonarqube-server/latest/analyzing-source-code/analysis-parameters/

    String scannerHome = tool SONARQUBE_SCANNER
    String scannerLauncher = "${scannerHome}/bin/sonar-scanner"
    String sonarProjectKey = env.SONAR_PROJECT_KEY
    String sonarHostUrl = 'http://localhost:9000/sonarqube'
    String sonarLogLevel = 'DEBUG' // LogLevel: INFO, DEBUG, TRACE
    String sonarVerbose = 'true' // This works only with LogLevel: DEBUG

    String sonarLangPatternsGroovy = '**/*.groovy,**/Jenkinsfile,**/JenkinsfileDeployment'
    String sonarSources = null
    String sonarTests = null
    String sonarTestInclusions = null
    String sonarExclusions = null

    if (purpose?.trim() == 'test') {
        // This is for validate test code quality
        sonarSources = 'server,client-portual'
        sonarExclusions = '**/*.test.js,**/*.test.tsx'
        sonarTests = 'server,client-portual'
        sonarTestInclusions = '**/*.test.js,**/*.test.tsx'
    } else {
        sonarSources = ''
        sonarExclusions = '**/python/log-template/logs.html,**/Builder.cs,**/build.gradle,**/Bash/**'
        sonarTests = ''
        sonarTestInclusions = ''
    }

    String sonarPythonVersion = '3.10'

    logger.stepInfo "Sonarqube scanner located at: ${scannerHome}"

    withSonarQubeEnv(SONARQUBE_SERVER) {
        shellScriptHelper(
            ShellLibrary.SonarqubeScanner,
            [
                scannerLauncher,
                sonarProjectKey,
                sonarHostUrl,
                sonarSources,
                sonarLogLevel,
                sonarVerbose,
                sonarLangPatternsGroovy,
                sonarExclusions,
                sonarPythonVersion,
                sonarTests,
                sonarTestInclusions
            ]
        )
    }

    logger.stepsGroupEnd('SonarQube Scanner')
}

// TODO: Refactor this code and verify the logic
def call(String purpose = '') {
    script {
        logger.stageStart(env.STAGE_NAME)
        dir("${env.PROJECT_DIR}") {
            catchError(buildResult: null, stageResult: Status.STAGE_STATUS.FAILURE) {
                sonarqubeScanner(purpose)
            }

            withCredentials([string(credentialsId: 'SonarQube', variable: 'SONAR_QUBE_AUTH_TOKEN')]) {
                catchError(buildResult: null, stageResult: Status.STAGE_STATUS.FAILURE) {
                    def generalUtil = load "${env.WORKSPACE}/groovy/generalHelper.groovy"
                    Map status = generalUtil.checkQualityGateStatus(SONAR_PROJECT_KEY, env.SONAR_QUBE_AUTH_TOKEN)

                    final String STATUS_OK = 'OK'

                    if ((status.entireCodeStatus != STATUS_OK) || (status.newCodeStatus != STATUS_OK)) {
                        echo "Entire Code Status: ${status.entireCodeStatus}, New Code Status: ${status.newCodeStatus}"
                        error('Quality gate failed!')
                    } else {
                        echo 'Quality gate passed!'
                    }
                }
            }
        }
        logger.stageEnd(env.STAGE_NAME)
    }
}
