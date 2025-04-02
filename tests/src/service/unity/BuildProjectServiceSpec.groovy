import spock.lang.Specification
import service.unity.BuildProjectService
import service.general.MockJenkinsFile

class BuildProjectServiceSpec extends Specification {

    def "checkLightingAndReflectionFiles should handle missing files"() {
        given: 'A mocked Jenkinsfile object using MockJenkinsFile'
        def jenkinsfile = new MockJenkinsFile(
                [PROJECT_DIR: '/mocked/project/dir'], { Map args ->
            if (args.script == "[ -f '/mocked/project/dir/Assets/Scenes/Main Scene/LightingData.asset' ]") {
                return 1 // File does not exist
            } else if (args.script == "[ -f '/mocked/project/dir/Assets/Scenes/Main Scene/ReflectionProbe-0.exr' ]") {
                return 1 // File does not exist
            } else {
                throw new Exception("Unexpected sh command: ${args.script}")
            }
                })

        and: 'An instance of BuildProjectService with the mocked Jenkinsfile'
        def buildProjectService = new BuildProjectService(jenkinsfile)

        when: 'Checking for lighting and reflection files'
        buildProjectService.checkLightingAndReflectionFiles()

        then: 'The method should echo the missing files and a warning message'
        noExceptionThrown()
    }

    def "checkLightingAndReflectionFiles should handle all files present"() {
        given: 'A mocked Jenkinsfile object using MockJenkinsFile'
        def jenkinsfile = new MockJenkinsFile(
                [PROJECT_DIR: '/mocked/project/dir'], { Map args ->
            println "Received script: ${args.script}" // print debugging information
            if (args.script == "[ -f '/mocked/project/dir/Assets/Scenes/Main Scene/LightingData.asset' ]") {
                return 0 // File exists
            } else if (args.script == "[ -f '/mocked/project/dir/Assets/Scenes/Main Scene/ReflectionProbe-0.exr' ]") {
                return 0 // File exists
            } else {
                throw new Exception("Unexpected sh command: ${args.script}")
            }
                })

        and: 'An instance of BuildProjectService with the mocked Jenkinsfile'
        def buildProjectService = new BuildProjectService(jenkinsfile)

        when: 'Checking for lighting and reflection files'
        buildProjectService.checkLightingAndReflectionFiles()

        then: 'The method should echo that all required files are present'
        noExceptionThrown()
    }

}
