package banking.web;

import java.nio.file.Path;

/**
 * Launches the banking system as a local web app:
 *   java -cp bin banking.web.WebMain
 * then open http://localhost:8080 in a browser.
 */
public class WebMain {
    public static void main(String[] args) throws Exception {
        int port = 8080;
        Path publicDir = Path.of("public").toAbsolutePath().normalize();

        WebServer server = new WebServer(port, publicDir);
        server.start();

        System.out.println("Credit Banking System web app running at http://localhost:" + port);
        System.out.println("Serving static files from: " + publicDir);
        System.out.println("Press Ctrl+C to stop.");
    }
}
