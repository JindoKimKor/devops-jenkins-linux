import spock.lang.Specification
import com.lesfurets.jenkins.unit.BasePipelineTest
import service.general.GitLFSHelper

class GitLFSHelperSpec extends Specification {

    // Create a BasePipelineTest instance to mock the Jenkins Script object
    def pipelineTest = new BasePipelineTest() {

        @Override
        void setUp() throws Exception {
            super.setUp()
            helper.registerAllowedMethod('sh', [Map], { Map args ->
                if (args.script == "git lfs ls-files | awk '\$2 == \"-\" {print \$3}'") {
                    return 'file1.lfs\nfile2.lfs' // Mocked missing files
                } else if (args.script == 'git lfs pull') {
                    return null // Mocked git lfs pull
                }
            })
            helper.registerAllowedMethod('echo', [String], { String message ->
                println "Echo: ${message}" // Optional: actual log output
            })
        }

    }

    /**
     * Test for checking and pulling untracked LFS files.
     */
    def "Check for untracked LFS files and pull them if necessary"() {
        given: 'Initialize the GitLFSHelper with the mocked script'
        pipelineTest.setUp() // Explicitly call setUp()
        def jenkinsScript = pipelineTest.helper
        def gitLFSHelper = new GitLFSHelper(jenkinsScript)

        when: 'Calling checkAndPullUntrackedLFSFiles'
        gitLFSHelper.checkAndPullUntrackedLFSFiles()

        then: 'Verify that the correct methods are called'
        1 * jenkinsScript.echo('Untracked large files detected: file1.lfs file2.lfs')
        1 * jenkinsScript.echo("Running 'git lfs pull' to resolve...")
        1 * jenkinsScript.sh('git lfs pull')
    }

    def "No untracked LFS files found"() {
        given: 'Initialize the GitLFSHelper with the mocked script'
        pipelineTest.setUp() // Explicitly call setUp()
        def jenkinsScript = pipelineTest.helper
        pipelineTest.helper.registerAllowedMethod('sh', [Map], { Map args ->
            if (args.script == "git lfs ls-files | awk '\$2 == \"-\" {print \$3}'") {
                return '' // No missing files
            }
        })
        def gitLFSHelper = new GitLFSHelper(jenkinsScript)

        when: 'Calling checkAndPullUntrackedLFSFiles'
        gitLFSHelper.checkAndPullUntrackedLFSFiles()

        then: 'Verify that no pull is performed'
        1 * jenkinsScript.echo('No untracked large files found.')
        0 * jenkinsScript.sh(_) // 'git lfs pull' should not be called
    }

    def "Exception handling when checking for untracked LFS files"() {
        given: 'Initialize the GitLFSHelper with the mocked script'
        pipelineTest.setUp() // Explicitly call setUp()
        def jenkinsScript = pipelineTest.helper
        pipelineTest.helper.registerAllowedMethod('sh', [Map], { Map args ->
            if (args.script == "git lfs ls-files | awk '\$2 == \"-\" {print \$3}'") {
                throw new Exception('Simulated error') // Simulate an exception
            }
        })
        def gitLFSHelper = new GitLFSHelper(jenkinsScript)

        when: 'Calling checkAndPullUntrackedLFSFiles'
        gitLFSHelper.checkAndPullUntrackedLFSFiles()

        then: 'Verify that the exception is handled'
        1 * jenkinsScript.echo('Failed to check for untracked LFS files: Simulated error')
    }

}
