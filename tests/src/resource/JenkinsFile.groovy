package service.general

/**
 * JenkinsFile Interface
 * - echo: Method to print a message
 * - sh: Method to execute a script and return the result
 * - getEnv: Method to provide environment variables
 */
interface JenkinsFile {

    void echo(String message)
    String sh(Map args)
    Map getEnv()

}

/**
 * MockJenkinsFile Class
 * - A mock class implementing the JenkinsFile interface
 */
class MockJenkinsFile implements JenkinsFile {

    // Map to store 'env' properties
    private Map env = [:]

    // Closure to define the behavior of the 'sh' method
    private Closure shStub

    /**
     * Constructor: Allows setting 'env' and 'sh' behavior.
     * @param env Map of environment variables
     * @param shStub Closure defining the behavior of the 'sh' method
     */
    MockJenkinsFile(Map env = [:], Closure shStub = null) {
        this.env = env
        this.shStub = shStub
    }

    @Override
    Map getEnv() {
        return env
    }

    @Override
    String sh(Map args) {
        if (shStub) {
            return shStub.call(args)
        } else {
            throw new UnsupportedOperationException('sh method is not implemented')
        }
    }

    @Override
    void echo(String message) {
        println "Mocked echo: $message"
    }

}
