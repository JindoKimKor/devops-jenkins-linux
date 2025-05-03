package resource

class ShellScripts {

    static final Map<String, Object> PRINT_JENKINS_ENV = [
        script: 'env',
        label: 'Print Jenkins Environment Variables',
        returnStdout: true
    ]

}
