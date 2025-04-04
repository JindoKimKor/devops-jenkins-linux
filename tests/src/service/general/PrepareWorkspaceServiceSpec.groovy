import spock.lang.Specification
import service.general.PrepareWorkspaceService
import service.general.JenkinsFile

class PrepareWorkspaceServiceSpec extends Specification {

    def "checkAndPullUntrackedLFSFiles should handle untracked LFS files"() {
        given: 'A mocked Jenkinsfile object'
        def jenkinsfile = Mock(JenkinsFile) // interface based Mock object

        and: "Stubbing the 'sh' and 'echo' methods"
        jenkinsfile.sh(_) >> { Map args ->
            if (args.script == "git lfs ls-files | awk '\$2 == \"-\" {print \$3}'") {
                return 'untracked_file_1\nuntracked_file_2'
            } else {
                throw new Exception("Unexpected sh command: ${args.script}")
            }
        }
        jenkinsfile.echo(_) >> { String message ->
            println "Mocked echo: $message"
        }

        and: 'An instance of PrepareWorkspaceService with the mocked Jenkinsfile'
        def prepareWorkspaceService = new PrepareWorkspaceService(jenkinsfile)

        when: 'There are untracked LFS files'
        prepareWorkspaceService.checkAndPullUntrackedLFSFiles()

        then: "The method should echo the untracked files and run 'git lfs pull'"
        1 * jenkinsfile.echo('Untracked large files detected: untracked_file_1\nuntracked_file_2')
        1 * jenkinsfile.echo("Running 'git lfs pull' to resolve...")
        1 * jenkinsfile.sh(script: 'git lfs pull', returnStdout: true)
    }

    def "checkAndPullUntrackedLFSFiles should handle no untracked LFS files"() {
        given: 'A mocked Jenkinsfile object'
        def jenkinsfile = Mock(JenkinsFile) // interface based Mock object

        and: "Stubbing the 'sh' and 'echo' methods"
        jenkinsfile.sh(_) >> { Map args ->
            if (args.script == "git lfs ls-files | awk '\$2 == \"-\" {print \$3}'") {
                return ''
            } else {
                throw new Exception("Unexpected sh command: ${args.script}")
            }
        }
        jenkinsfile.echo(_) >> { String message ->
            println "Mocked echo: $message"
        }

        and: 'An instance of PrepareWorkspaceService with the mocked Jenkinsfile'
        def prepareWorkspaceService = new PrepareWorkspaceService(jenkinsfile)

        when: 'There are no untracked LFS files'
        prepareWorkspaceService.checkAndPullUntrackedLFSFiles()

        then: 'The method should echo that no untracked files were found'
        1 * jenkinsfile.echo('No untracked large files found.')
        0 * jenkinsfile.sh(script: 'git lfs pull', returnStdout: true)
    }

}
