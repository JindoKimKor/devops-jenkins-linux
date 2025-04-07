import spock.lang.Specification
import groovy.io.FileType

class JsHelperSpec extends Specification {

    def "findTestingDirs should return directories containing package.json"() {
        setup:
        // Create a temporary directory structure for testing
        def tempDir = new File('tempTestDir')
        tempDir.mkdirs()

        // Create subdirectories and files
        def dir1 = new File(tempDir, 'subDir1')
        dir1.mkdirs()
        new File(dir1, 'package.json').text = '{"name": "test-package-1"}'

        def dir2 = new File(tempDir, 'subDir2')
        dir2.mkdirs()
        new File(dir2, 'package.json').text = '{"name": "test-package-2"}'

        def dir3 = new File(tempDir, 'subDir3')
        dir3.mkdirs()
        // No package.json in this directory

        // Load the helper script (adjust the path as needed)
        def helper = new GroovyScriptEngine('./groovy').with {
            loadScriptByName('jsHelper.groovy').newInstance()
        }

        // Create a mocked pipeline object that implements findFiles
        def mockPipeline = [ findFiles: { Map args ->
            // The glob is expected to be something like "${projectFolder}/*/package.json"
            // Here we simulate a search within tempDir by returning file objects for subDir1 and subDir2
            def glob = args.glob
            if (glob.contains(tempDir.absolutePath)) {
                return [
                    [ path: new File(dir1, 'package.json').absolutePath ],
                    [ path: new File(dir2, 'package.json').absolutePath ]
                ]
            }
            return []
        }]

        // Inject the mock pipeline context
        helper.pipelineHelper(mockPipeline)

        when:
        // Call the method under test
        def result = helper.findTestingDirs(tempDir.absolutePath)

        then:
        // Verify the result returns the parent directories of the package.json files
        result.split(',') as Set == [dir1.absolutePath, dir2.absolutePath] as Set

        cleanup:
        // Clean up temporary files and directories
        tempDir.deleteDir()
    }

    def "findTestingDirs should return an empty string if no package.json is found"() {
        setup:
        // Create an empty temporary directory
        def tempDir = new File('tempEmptyDir')
        tempDir.mkdirs()

        def helper = new GroovyScriptEngine('./groovy').with {
            loadScriptByName('jsHelper.groovy').newInstance()
        }

        // Create a mock pipeline that returns an empty list for findFiles
        def mockPipeline = [ findFiles: { Map args -> 
            return [] 
        }]

        helper.pipelineHelper(mockPipeline)

        when:
        def result = helper.findTestingDirs(tempDir.absolutePath)

        then:
        result == ""

        cleanup:
        tempDir.deleteDir()
    }
}
