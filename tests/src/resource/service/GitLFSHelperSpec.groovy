import spock.lang.Specification
import sharedLibraries.src.resource.service.GitLFSHelper

class GitLFSHelperSpec extends Specification {

    def "Check for untracked LFS files and pull them if necessary"() {
        given: 'A mocked Jenkins script object'
        def mockScript = Mock(Object) // Jenkins Script object mocking
        def gitLFSHelper = new GitLFSHelper(mockScript)

        when: 'There are untracked LFS files'
        mockScript.sh(script: "git lfs ls-files | awk '\$2 == \"-\" {print \$3}'", returnStdout: true) >> 'file1.lfs\nfile2.lfs'
        mockScript.sh('git lfs pull') >> null

        gitLFSHelper.checkAndPullUntrackedLFSFiles()

        then: "The method should detect untracked files and run 'git lfs pull'"
        1 * mockScript.echo('Untracked large files detected: file1.lfs file2.lfs')
        1 * mockScript.echo("Running 'git lfs pull' to resolve...")
        1 * mockScript.sh('git lfs pull')
    }

    def "No untracked LFS files found"() {
        given: 'A mocked Jenkins script object'
        def mockScript = Mock(Object) // Jenkins Script object mocking
        def gitLFSHelper = new GitLFSHelper(mockScript)

        when: 'There are no untracked LFS files'
        mockScript.sh(script: "git lfs ls-files | awk '\$2 == \"-\" {print \$3}'", returnStdout: true) >> ''

        gitLFSHelper.checkAndPullUntrackedLFSFiles()

        then: 'The method should log that no untracked files were found'
        1 * mockScript.echo('No untracked large files found.')
        0 * mockScript.sh('git lfs pull') // 'git lfs pull' should not be called
    }

    def "Exception handling when checking for untracked LFS files"() {
        given: 'A mocked Jenkins script object'
        def mockScript = Mock(Object) // Jenkins Script object mocking
        def gitLFSHelper = new GitLFSHelper(mockScript)

        when: 'An exception occurs while checking for untracked LFS files'
        mockScript.sh(script: "git lfs ls-files | awk '\$2 == \"-\" {print \$3}'", returnStdout: true) >> { throw new Exception('Simulated error') }

        gitLFSHelper.checkAndPullUntrackedLFSFiles()

        then: 'The method should handle the exception and log the error'
        1 * mockScript.echo('Failed to check for untracked LFS files: Simulated error')
    }

}
