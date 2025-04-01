import spock.lang.Specification

class UnityHelperSpec extends Specification {

    def helper
    def projectDIR

    def setup() {
        // Configure script directory (environment variable or default value)
        def scriptDir = System.getenv('SCRIPT_DIR') ?: './groovy'

        // Verify script file exists
        def helperFile = new File(scriptDir, 'unityHelper.groovy')
        if (!helperFile.exists()) {
            throw new FileNotFoundException("Helper script not found at ${helperFile.absolutePath}")
        }

        // Load script using GroovyScriptEngine
        def engine = new GroovyScriptEngine(scriptDir)
        helper = engine.with {
            def scriptClass = loadScriptByName('unityHelper.groovy')
            scriptClass.newInstance()
        }

        // Jenkins Script object mocking
        helper.metaClass.script = Mock(Object)

        // Set environment variable
        projectDIR = System.getenv('PROJECT_DIR')
        if (!projectDIR) {
            throw new IllegalArgumentException('PROJECT_DIR environment variable is not set')
        }
    }

    def "Ensure file exists when file exists"() {
        given: 'Mock the fileExistsShellScript method to return true'
        helper.metaClass.fileExistsShellScript = { String filePath -> true }

        when: 'Calling ensureFileExistOrWarn with an existing file path'
        boolean result = helper.ensureFileExistOrWarn('/path/to/existing/file')

        then: 'The method should return true and not call warnError or error'
        result == true
        0 * helper.script.warnError(_) // warnError should not be called
        0 * helper.script.error(_)     // error should not be called
    }

    def "Ensure file does not exist when file does not exist"() {
        given: 'Mock the fileExistsShellScript method to return false'
        helper.metaClass.fileExistsShellScript = { String filePath -> false }

        when: 'Calling ensureFileExistOrWarn with a non-existing file path'
        boolean result = helper.ensureFileExistOrWarn('/path/to/nonexistent/file', 'Custom warning message')

        then: 'The method should return false and call warnError and error'
        result == false
        1 * helper.script.warnError('Custom warning message: File does not exist at /path/to/nonexistent/file')
        1 * helper.script.error('')
    }

    def "Ensure file existence check handles exceptions"() {
        given: 'Mock the fileExistsShellScript method to throw an exception'
        helper.metaClass.fileExistsShellScript = { String filePath -> throw new Exception('Simulated file check error') }

        when: 'Calling ensureFileExistOrWarn'
        boolean result = helper.ensureFileExistOrWarn('/path/to/file')

        then: 'The method should handle the exception and return false'
        result == false
        1 * helper.script.warnError('File not found: File does not exist at /path/to/file')
        1 * helper.script.error('')
    }

}
