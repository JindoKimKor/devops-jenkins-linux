package service.unity.buildProject

class LightAndReflectionFileChecker {

    // Jenkins Script object
    def jenkinsfile

    /**
     * Inject Jenkinsfile object
     */
    LightAndReflectionFileChecker(jenkinsfile) {
        this.jenkinsfile = jenkinsfile
    }

    /**
     * Validate Lighting and Reflection files
     */
    void validateFiles() {
        jenkinsfile.echo('Checking Lighting and Reflection files...')

        def lightingFilePath = "${jenkinsfile.env.PROJECT_DIR}/Assets/Scenes/Main Scene/LightingData.asset"
        def reflectionProbeFilePath = "${jenkinsfile.env.PROJECT_DIR}/Assets/Scenes/Main Scene/ReflectionProbe-0.exr"

        [lightingFilePath, reflectionProbeFilePath].each { filePath ->
            def fileName = filePath.tokenize('/')[-1]
            if (jenkinsfile.sh(script: "[ -f '${filePath}' ]", returnStatus: true) != 0) {
                jenkinsfile.echo("File not found: ${fileName}")
                jenkinsfile.echo('If WebGL build has a lighting issue, please check these files.')
            }
        }
    }

}
