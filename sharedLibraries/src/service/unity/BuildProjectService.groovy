package service.unity

class BuildProjectService {

    // Jenkins Script object
    def jenkinsfile

    /**
     * Inject Jenkinsfile object
     */
    BuildProjectService(jenkinsfile) {
        this.jenkinsfile = jenkinsfile
    }

    /**
     * Validate Lighting and Reflection files
     */
    void checkLightingAndReflectionFiles() {
        jenkinsfile.echo('Checking Lighting and Reflection files...')

        // Define file paths
        def lightingFilePath = "${jenkinsfile.env.PROJECT_DIR}/Assets/Scenes/Main Scene/LightingData.asset"
        def reflectionProbeFilePath = "${jenkinsfile.env.PROJECT_DIR}/Assets/Scenes/Main Scene/ReflectionProbe-0.exr"

        // Store missing files
        def missingFiles = []

        // Check file existence
        [lightingFilePath, reflectionProbeFilePath].each { filePath ->
            def fileName = filePath.tokenize('/')[-1]
            if (jenkinsfile.sh(script: "[ -f '${filePath}' ]", returnStatus: true) != 0) {
                missingFiles << fileName
            }
        }

        // Print missing files
        if (missingFiles) {
            jenkinsfile.echo("Missing files: ${missingFiles.join(', ')}")
            jenkinsfile.echo('If WebGL build has a lighting issue, please check these files.')
        } else {
            jenkinsfile.echo('All required files are present.')
        }
    }

}
