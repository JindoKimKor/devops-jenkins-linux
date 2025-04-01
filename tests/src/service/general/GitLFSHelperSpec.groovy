import com.homeaway.devtools.jenkins.testing.JenkinsPipelineSpecification
import jenkins.model.Jenkins
import service.general.GitLFSHelper

class GitLFSHelperSpec extends JenkinsPipelineSpecification {

    def "Check untracked LFS files and pull them"() {
        given:
        // Mock 'Jenkins' object using getPipelineMock()
        def jenkinsfile = getPipelineMock('sh')
        def echoMessages = []
        def shCommands = []

        // Mock 'sh' method
        jenkinsfile.metaClass.call = { Map args ->
            shCommands << args.script
            if (args.script == "git lfs ls-files | awk '\$2 == \"-\" {print \$3}'") {
                return 'file1.lfs\nfile2.lfs'.trim() // Mocked untracked files
            } else if (args.script == 'git lfs pull') {
                return null
            }
        }

        // Mock 'echo' method
        def echoMock = getPipelineMock('echo')
        echoMock.metaClass.call = { String message ->
            echoMessages << message
            println "Echo: ${message}"
        }

        def gitLFSHelper = new GitLFSHelper(jenkinsfile)

        when:
        gitLFSHelper.checkAndPullUntrackedLFSFiles()

        then:
        echoMessages == [
            'Untracked large files detected: file1.lfs\nfile2.lfs',
            "Running 'git lfs pull' to resolve..."
        ]
        shCommands == [
            "git lfs ls-files | awk '\$2 == \"-\" {print \$3}'",
            'git lfs pull'
        ]
    }

    def "No untracked LFS files found"() {
        given:
        // Mock 'Jenkins' object using getPipelineMock()
        def jenkinsfile = getPipelineMock('sh')
        def echoMessages = []
        def shCommands = []

        // Mock 'sh' method
        jenkinsfile.metaClass.call = { Map args ->
            shCommands << args.script
            if (args.script == "git lfs ls-files | awk '\$2 == \"-\" {print \$3}'") {
                return ''.trim() // No untracked files
            }
        }

        // Mock 'echo' method
        def echoMock = getPipelineMock('echo')
        echoMock.metaClass.call = { String message ->
            echoMessages << message
            println "Echo: ${message}"
        }

        def gitLFSHelper = new GitLFSHelper(jenkinsfile)

        when:
        gitLFSHelper.checkAndPullUntrackedLFSFiles()

        then:
        echoMessages == ['No untracked large files found.']
        shCommands == ["git lfs ls-files | awk '\$2 == \"-\" {print \$3}'"]
    }

    def "Exception handling during LFS check"() {
        given:
        // Mock 'Jenkins' object using getPipelineMock()
        def jenkinsfile = getPipelineMock('sh')
        def echoMessages = []
        def shCommands = []

        // Mock 'sh' method
        jenkinsfile.metaClass.call = { Map args ->
            shCommands << args.script
            if (args.script == "git lfs ls-files | awk '\$2 == \"-\" {print \$3}'") {
                throw new Exception('Simulated error')
            }
        }

        // Mock 'echo' method
        def echoMock = getPipelineMock('echo')
        echoMock.metaClass.call = { String message ->
            echoMessages << message
            println "Echo: ${message}"
        }

        def gitLFSHelper = new GitLFSHelper(jenkinsfile)

        when:
        gitLFSHelper.checkAndPullUntrackedLFSFiles()

        then:
        echoMessages.any { it.contains('Failed to check for untracked LFS files') }
        shCommands == ["git lfs ls-files | awk '\$2 == \"-\" {print \$3}'"]
    }

}
