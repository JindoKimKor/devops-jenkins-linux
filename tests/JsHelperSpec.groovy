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
        def mockPipeline = [
            findFiles: { Map args ->
                def glob = args.glob
                def baseDir = args.dir ?: '.'
                if (glob == '*/package.json') {
                    return [
                        [ path: new File(new File(baseDir, 'subDir1'), 'package.json').absolutePath.replace('\\', '/') ],
                        [ path: new File(new File(baseDir, 'subDir2'), 'package.json').absolutePath.replace('\\', '/') ]
                    ]
                }
                return []
            },
            dir: { String path, Closure body ->
                if (path == tempDir.absolutePath.replace('\\', '/')) {
                    body.call()
                }
            }
        ]

            // Inject the mock pipeline context
        helper.pipelineHelper(mockPipeline)

        when:
        // Call the method under test
        def result = helper.findTestingDirs(tempDir.absolutePath.replace('\\', '/'))

        then:
        // Verify the result returns the parent directories of the package.json files
        def expectedDirectories = [
            new File(tempDir, 'subDir1').absolutePath.replace('\\', '/'),
            new File(tempDir, 'subDir2').absolutePath.replace('\\', '/')
        ] as Set
        result.split(',') as Set == expectedDirectories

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
