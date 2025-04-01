import service.general.GitLFSHelper

class GitLFSHelperSpec extends GroovyTestCase {

    def "Check untracked LFS files and pull them"() {
        given:
        def echoMessages = []
        def shCommands = []

        // Jenkins Script object mocking
        def jenkinsfile = new Expando()
        jenkinsfile.sh = { Map args ->
            shCommands << args.script
            if (args.script == "git lfs ls-files | awk '\$2 == \"-\" {print \$3}'") {
                return 'file1.lfs\nfile2.lfs' // Mocked untracked files
            } else if (args.script == 'git lfs pull') {
                return null
            }
        }
        jenkinsfile.echo = { String message ->
            echoMessages << message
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
        def echoMessages = []
        def shCommands = []

        def jenkinsfile = new Expando()
        jenkinsfile.sh = { Map args ->
            shCommands << args.script
            if (args.script == "git lfs ls-files | awk '\$2 == \"-\" {print \$3}'") {
                return '' // No untracked files
            }
        }
        jenkinsfile.echo = { String message ->
            echoMessages << message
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
        def echoMessages = []
        def shCommands = []

        def jenkinsfile = new Expando()
        jenkinsfile.sh = { Map args ->
            shCommands << args.script
            if (args.script == "git lfs ls-files | awk '\$2 == \"-\" {print \$3}'") {
                throw new Exception('Simulated error')
            }
        }
        jenkinsfile.echo = { String message ->
            echoMessages << message
        }

        def gitLFSHelper = new GitLFSHelper(jenkinsfile)

        when:
        gitLFSHelper.checkAndPullUntrackedLFSFiles()

        then:
        echoMessages == ['Failed to check for untracked LFS files: Simulated error']
        shCommands == ["git lfs ls-files | awk '\$2 == \"-\" {print \$3}'"]
    }

}
