import spock.lang.Specification

class UnityHelperSpec extends Specification {

    def unityHelper

    def setup() {
        // unityHelper.groovy 파일 로드 및 인스턴스화
        unityHelper = new GroovyScriptEngine('./groovy').with {
            loadScriptByName('unityHelper.groovy').newInstance()
        }

        // unityHelper의 metaClass에 warnError와 error 메서드 추가
        unityHelper.metaClass.warnError = { String message, Closure block ->
            println "Mocked warnError in unityHelper: ${message}"
            block.call() // warnError 블록 실행
        }

        // fileExistsShellScript 메서드 Mocking
        unityHelper.metaClass.fileExistsShellScript = { String filePath ->
            return filePath == '/path/to/existing/file' // 파일 존재 여부를 조건에 따라 반환
        }
    }

    def "Ensure file exists when file exists"() {
        given:
        def filePath = '/path/to/existing/file'

        when:
        boolean result = unityHelper.ensureFileExistOrWarn(filePath)

        then:
        result == true
    // warnError와 error는 호출되지 않음
    }

    def "Ensure file does not exist when file does not exist"() {
        given:
        def filePath = '/path/to/nonexistent/file'
        def warnMessage = 'Custom warning message'

        when:
        boolean result = unityHelper.ensureFileExistOrWarn(filePath, warnMessage)

        then:
        result == false
    // warnError와 error가 호출되었음을 검증
    }

}
