package api;

import org.glassfish.grizzly.http.server.HttpServer;
import org.glassfish.jersey.grizzly2.httpserver.GrizzlyHttpServerFactory;

import java.io.IOException;
import java.net.URI;
import java.util.concurrent.CountDownLatch;

public class Main {

    private static final URI BASE_URI = URI.create("http://localhost:8080/");

    public static HttpServer startServer(URI baseUri) throws IOException {
        HttpServer server = GrizzlyHttpServerFactory.createHttpServer(baseUri, new ApiConfiguration(), false);
        server.start();
        return server;
    }

    public static void main(String[] args) throws IOException, InterruptedException {
        HttpServer server = startServer(BASE_URI);
        Runtime.getRuntime().addShutdownHook(new Thread(server::shutdownNow, "api-shutdown"));
        System.out.println("API disponible sur " + BASE_URI);

        try {
            new CountDownLatch(1).await();
        } finally {
            server.shutdownNow();
        }
    }
}
