import com.homeaway.devtools.jenkins.testing.JenkinsPipelineSpecification
import service.general.GitLFSHelper

class GitLFSHelperSpec extends JenkinsPipelineSpecification {

    def "checkAndPullUntrackedLFSFiles should echo and pull when untracked files exist"() {
        given:
        def mockJenkinsfile = Mock()
        def gitLFSHelper = new GitLFSHelper(mockJenkinsfile)
        helper.registerAllowedMethod('sh', [Map], { Map args ->
            if (args.script == "git lfs ls-files | awk '\$2 == \"-\" {print \$3}'") {
                return 'file1.bin\nfile2.bin'.trim()
            } else if (args.script == 'git lfs pull') {
                return null
            }
        })

        when:
        gitLFSHelper.checkAndPullUntrackedLFSFiles()

        then:
        interaction {
            1 * mockJenkinsfile.sh(script: "git lfs ls-files | awk '\$2 == \"-\" {print \$3}'", returnStdout: true)
            1 * mockJenkinsfile.echo('Untracked large files detected: file1.bin\nfile2.bin')
            1 * mockJenkinsfile.echo("Running 'git lfs pull' to resolve...")
            1 * mockJenkinsfile.sh('git lfs pull')
            0 * _ // other method calls should not be made
        }
    }

    def "checkAndPullUntrackedLFSFiles should only echo when no untracked files exist"() {
        given:
        def mockJenkinsfile = Mock()
        def gitLFSHelper = new GitLFSHelper(mockJenkinsfile)
        helper.registerAllowedMethod('sh', [Map], { Map args ->
            if (args.script == "git lfs ls-files | awk '\$2 == \"-\" {print \$3}'") {
                return ''.trim()
            }
        })

        when:
        gitLFSHelper.checkAndPullUntrackedLFSFiles()

        then:
        interaction {
            1 * mockJenkinsfile.sh(script: "git lfs ls-files | awk '\$2 == \"-\" {print \$3}'", returnStdout: true)
            1 * mockJenkinsfile.echo('No untracked large files found.')
            0 * mockJenkinsfile.sh(_) // 'git lfs pull' should not be called
            0 * _ // other method calls should not be made
        }
    }

    def "checkAndPullUntrackedLFSFiles should echo error message when sh command fails"() {
        given:
        def mockJenkinsfile = Mock()
        def gitLFSHelper = new GitLFSHelper(mockJenkinsfile)
        helper.registerAllowedMethod('sh', [Map], { Map args ->
            if (args.script == "git lfs ls-files | awk '\$2 == \"-\" {print \$3}'") {
                throw new Exception('Git command failed')
            }
        })

        when:
        gitLFSHelper.checkAndPullUntrackedLFSFiles()

        then:
        interaction {
            1 * mockJenkinsfile.sh(script: "git lfs ls-files | awk '\$2 == \"-\" {print \$3}'", returnStdout: true)
            1 * mockJenkinsfile.echo({ it.contains('Failed to check for untracked LFS files') })
            0 * mockJenkinsfile.sh(_) // 'git lfs pull' should not be called
            0 * _ // other method calls should not be made
        }
    }

}
