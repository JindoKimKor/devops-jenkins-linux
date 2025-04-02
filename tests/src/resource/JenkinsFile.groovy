package service.general

interface JenkinsFile {

    void echo(String message)
    String sh(Map args)

}
