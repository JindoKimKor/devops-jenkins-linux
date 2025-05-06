import resource.Status

// TODO: Refactor this code and verify the logic
def call() {
    steps {
        dir("${env.PROJECT_DIR}") {
            pwd()
            script {
                catchError(buildResult: Status.BUILD_STATUS.SUCCESS, stageResult: Status.STAGE_STATUS.FAILURE) {
                    String scannerHome = tool SONARQUBE_SCANNER
                    echo "SonarQube scanner located at: ${scannerHome}"

                    withSonarQubeEnv(SONARQUBE_SERVER) {
                        String sonarCommand = "\"${scannerHome}/bin/sonar-scanner\" " +
                    "\"-Dsonar.projectKey=${env.SONAR_PROJECT_KEY}\" " +
                    '\"-Dsonar.host.url=http://localhost:9000/sonarqube\" ' +
                    '\"-Dsonar.sources=.\" ' +
                    '\"-Dsonar.log.level=DEBUG\" ' +
                    '\"-Dsonar.verbose=true\" ' +
                    '\"-Dsonar.lang.patterns.grvy="**/*.groovy,**/Jenkinsfile,**/JenkinsfileDeployment"\" ' +
                    '\"-Dsonar.exclusions=**/python/log-template/logs.html,**/Builder.cs,**/build.gradle,**/Bash/**\" ' +
                    '\"-Dsonar.python.version=3.10\"'

                        echo "Executing SonarQube scanner with command: ${sonarCommand}"
                        sh sonarCommand
                    }
                }
            }
        }

        withCredentials([string(credentialsId: 'SonarQube', variable: 'SONAR_QUBE_AUTH_TOKEN')]) {
            script {
                catchError(buildResult: Status.BUILD_STATUS.SUCCESS, stageResult: Status.STAGE_STATUS.FAILURE) {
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
    }
}
