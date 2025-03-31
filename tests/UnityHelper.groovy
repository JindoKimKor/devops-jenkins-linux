import spock.lang.Specification

class UnityHelper extends Specification {

    GroovyScriptEngine helper
    String projectDIR

    def setup() {
        helper = new GroovyScriptEngine('./groovy').with {
            loadScriptByName('unityHelper.groovy').newInstance()
        }
        projectDIR = System.getenv('PROJECT_DIR')
    }
}
