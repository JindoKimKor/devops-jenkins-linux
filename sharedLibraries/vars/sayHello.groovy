// vars/sayHello.groovy

/**
 * Prints a greeting message.
 * @param name The name to greet. Defaults to 'World'.
 */
def call(String name = 'World') {
    // 'echo' is a standard Jenkins Pipeline step available here
    echo "Hello, ${name}! This message came from the global library."
}