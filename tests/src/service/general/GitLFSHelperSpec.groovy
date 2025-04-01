import spock.lang.Specification
import com.lesfurets.jenkins.unit.BasePipelineTest
import service.general.GitLFSHelper

class GitLFSHelperSpec extends BasePipelineTest {

    def "Check for untracked LFS files and pull them if necessary"() {
        given: 'Initialize the GitLFSHelper with the mocked script'
        def gitLFSHelper = new GitLFSHelper(this)

        and: 'Mock the behavior of sh command to return untracked files'
        helper.registerAllowedMethod('sh', [Map], { Map args ->
            if (args.script == "git lfs ls-files | awk '\$2 == \"-\" {print \$3}'") {
                return 'file1.lfs\nfile2.lfs'
            } else if (args.script == 'git lfs pull') {
                return null
            }
        })

        when: 'Calling checkAndPullUntrackedLFSFiles'
        gitLFSHelper.checkAndPullUntrackedLFSFiles()

        then: 'Verify that the correct methods are called'
        1 * helper.echo('Untracked large files detected: file1.lfs file2.lfs')
        1 * helper.echo("Running 'git lfs pull' to resolve...")
    }

    def "No untracked LFS files found"() {
        given: 'Initialize the GitLFSHelper with the mocked script'
        def gitLFSHelper = new GitLFSHelper(this)

        and: 'Mock the behavior of sh command to return no files'
        helper.registerAllowedMethod('sh', [Map], { Map args ->
            if (args.script == "git lfs ls-files | awk '\$2 == \"-\" {print \$3}'") {
                return ''
            }
        })

        when: 'Calling checkAndPullUntrackedLFSFiles'
        gitLFSHelper.checkAndPullUntrackedLFSFiles()

        then: 'Verify that no pull is performed'
        1 * helper.echo('No untracked large files found.')
        0 * helper.sh(_) // 'git lfs pull' should not be called
    }

    def "Exception handling when checking for untracked LFS files"() {
        given: 'Initialize the GitLFSHelper with the mocked script'
        def gitLFSHelper = new GitLFSHelper(this)

        and: 'Mock the behavior of sh command to throw an exception'
        helper.registerAllowedMethod('sh', [Map], { Map args ->
            if (args.script == "git lfs ls-files | awk '\$2 == \"-\" {print \$3}'") {
                throw new Exception('Simulated error')
            }
        })

        when: 'Calling checkAndPullUntrackedLFSFiles'
        gitLFSHelper.checkAndPullUntrackedLFSFiles()

        then: 'Verify that the exception is handled'
        1 * helper.echo('Failed to check for untracked LFS files: Simulated error')
    }

}
