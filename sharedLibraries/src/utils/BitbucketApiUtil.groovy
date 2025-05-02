package utils

import javax.net.ssl.SSLHandshakeException
import javax.net.ssl.SSLSocket
import javax.net.ssl.SSLSocketFactory
import java.net.Socket
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.net.URL
import java.io.OutputStream
import java.io.OutputStreamWriter
import java.io.PrintWriter
import java.io.InputStream
import java.io.InputStreamReader
import java.io.BufferedReader
import java.nio.charset.StandardCharsets
import java.util.stream.Collectors
import java.io.Serializable // Import Serializable interface

// Declare the utility class as Serializable (defensive practice)
class BitbucketApiUtil implements Serializable {

    // Add serialVersionUID
    private static final long serialVersionUID = 1L

    // Logger to be injected from external (e.g., vars script)
    def jenkinsfile
    def logger
    // Constructor: accepts a logger object and assigns it to the member variable
    BitbucketApiUtil(def jenkinsfile) {
        this.jenkinsfile = jenkinsfile // use 'this' to clarify the member variable
        this.logger = jenkinsfile.logger
    }

    /**
     * Sends build status to Bitbucket API.
     * All networking and resource handling is managed within this method.
     * @param apiUrl API endpoint URL
     * @param requestBodyJson JSON string for the API request body
     * @param bearerToken Bearer token for authentication
     * @return API response body as a string (on success), or throws an exception on failure
     */
    String sendStatus(URL apiUrl, String requestBodyJson, String bearerToken) throws Exception {
        final int port = 443
        String host = apiUrl.getHost()
        String path = apiUrl.getPath()
        byte[] requestBodyBytes = requestBodyJson.getBytes(StandardCharsets.UTF_8)
        String response = ""

        Socket plainSocket = null
        SSLSocketFactory factory = null
        SSLSocket sslSocket = null
        final Boolean autoCloseSocket = true // Let SSLSocket close the underlying socket automatically

        OutputStream outputStream = null
        OutputStreamWriter outputStreamWriter = null
        PrintWriter printWriter = null
        InputStream inputStream = null
        InputStreamReader inputStreamReader = null
        BufferedReader bufferedReader = null

        // Enclose entire network logic in try-catch-finally
        try {
            // 1. Create and connect a plain socket
            logger.stepProcessing("[BitbucketApiUtil] Creating plain socket to ${host}:${port}...")
            plainSocket = new Socket(host, port)
            logger.stepProcessing("[BitbucketApiUtil] TCP socket connection established: ${plainSocket}")

            // 2. Wrap the socket with SSL and perform the handshake
            logger.stepProcessing("[BitbucketApiUtil] Wrapping socket with SSL...")
            factory = (SSLSocketFactory) SSLSocketFactory.getDefault()
            sslSocket = (SSLSocket) factory.createSocket(plainSocket, host, port, autoCloseSocket)
            logger.stepProcessing("[BitbucketApiUtil] Starting TLS Handshake...")
            sslSocket.startHandshake()
            logger.stepProcessing("[BitbucketApiUtil] TLS Handshake completed: ${sslSocket}")
            logger.stepProcessing("[BitbucketApiUtil] Cipher suite: ${sslSocket.getSession().getCipherSuite()}")

            // 3. Send request and read response (use internal try-finally for stream management)
            logger.stepProcessing("[BitbucketApiUtil] Sending HTTPS Request...")
            try {
                outputStream = sslSocket.getOutputStream()
                outputStreamWriter = new OutputStreamWriter(outputStream, StandardCharsets.UTF_8)
                printWriter = new PrintWriter(outputStreamWriter, true) // autoFlush true
                inputStream = sslSocket.getInputStream()
                inputStreamReader = new InputStreamReader(inputStream, StandardCharsets.UTF_8)
                bufferedReader = new BufferedReader(inputStreamReader)

                // Build HTTP request
                String httpRequest = "POST ${path} HTTP/1.1\r\n"
                httpRequest += "Host: ${host}\r\n"
                httpRequest += "Content-Type: application/json\r\n"
                httpRequest += "Authorization: Bearer ${bearerToken}\r\n"
                httpRequest += "Content-Length: ${requestBodyBytes.length}\r\n"
                httpRequest += "\r\n"
                httpRequest += requestBodyJson

                logger.stepProcessing('[BitbucketApiUtil] HTTP Request prepared. Sending...')
                printWriter.print(httpRequest)
                logger.stepProcessing('[BitbucketApiUtil] HTTP Request written.')
                printWriter.flush()
                logger.stepProcessing('[BitbucketApiUtil] HTTP Request flushed.')

                // Read response
                logger.stepProcessing('[BitbucketApiUtil] Reading response...')
                StringBuilder sb = new StringBuilder()
                String line
                while ((line = bufferedReader.readLine()) != null) {
                    sb.append(line).append('\n')
                }
                response = sb.toString()
                logger.stepProcessing('[BitbucketApiUtil] Response received.')
            } finally {
                // Close resources from innermost to outermost
                try {
                    if (bufferedReader != null) {
                        bufferedReader.close()
                        logger.stepProcessing("[BitbucketApiUtil] BufferedReader closed.")
                    }
                } catch (IOException e) {
                    logger.stepError("[BitbucketApiUtil] Failed closing BufferedReader: ${e.message}")
                }

                try {
                    if (inputStreamReader != null) {
                        inputStreamReader.close()
                        logger.stepProcessing("[BitbucketApiUtil] InputStreamReader closed.")
                    }
                } catch (IOException e) {
                    logger.stepError("[BitbucketApiUtil] Failed closing InputStreamReader: ${e.message}")
                }

                try {
                    if (inputStream != null) {
                        inputStream.close()
                        logger.stepProcessing("[BitbucketApiUtil] InputStream closed.")
                    }
                } catch (IOException e) {
                    logger.stepError("[BitbucketApiUtil] Failed closing InputStream: ${e.message}")
                }

                if (printWriter != null) {
                    printWriter.close()
                    logger.stepProcessing("[BitbucketApiUtil] PrintWriter closed.")
                    if (printWriter.checkError()) {
                        logger.stepError("[BitbucketApiUtil] Error flag set on PrintWriter.")
                    }
                }

                try {
                    if (outputStreamWriter != null) {
                        outputStreamWriter.close()
                        logger.stepProcessing("[BitbucketApiUtil] OutputStreamWriter closed.")
                    }
                } catch (IOException e) {
                    logger.stepError("[BitbucketApiUtil] Failed closing OutputStreamWriter: ${e.message}")
                }

                try {
                    if (outputStream != null) {
                        outputStream.close()
                        logger.stepProcessing("[BitbucketApiUtil] OutputStream closed.")
                    }
                } catch (IOException e) {
                    logger.stepError("[BitbucketApiUtil] Failed closing OutputStream: ${e.message}")
                }
            }
        } catch (Exception e) {
            logger.stepError("[BitbucketApiUtil] Exception during API call execution: ${e}")
            def sw = new StringWriter() e.printStackTrace(new PrintWriter(sw)) logger.stepError(sw.toString())
            throw e
        } finally {
            // Attempt to close SSL socket first
            if (sslSocket != null && !sslSocket.isClosed()) {
                try {
                    logger.stepProcessing("[BitbucketApiUtil] Closing SSL socket...")
                    sslSocket.close()
                    logger.stepProcessing("[BitbucketApiUtil] SSL socket closed successfully.")
                } catch (IOException e) {
                    logger.stepError("[BitbucketApiUtil] Failed to close SSL socket: ${e.message}")
                }
            }
            // If SSL socket was not used or failed to close, attempt to close plain socket
            else if (plainSocket != null && !plainSocket.isClosed()) {
                try {
                    logger.stepProcessing("[BitbucketApiUtil] Closing plain socket...")
                    plainSocket.close()
                    logger.stepProcessing("[BitbucketApiUtil] Plain socket closed successfully.")
                } catch (IOException e) {
                    logger.stepError("[BitbucketApiUtil] Failed to close plain socket: ${e.message}")
                }
            }
        }

        return response // Return response on success
    }
}
