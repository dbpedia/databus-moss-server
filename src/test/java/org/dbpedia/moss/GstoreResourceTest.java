package org.dbpedia.moss;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.concurrent.atomic.AtomicInteger;

import org.apache.jena.rdf.model.ModelFactory;
import org.apache.jena.riot.Lang;
import org.dbpedia.moss.app.ENV;
import org.dbpedia.moss.storage.GstoreResource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.sun.net.httpserver.HttpServer;

class GstoreResourceTest {
    private HttpServer server;
    private String previousGstoreUrl;
    private String previousMossUrl;
    private final AtomicInteger status = new AtomicInteger(200);

    @BeforeEach
    void startServer() throws IOException {
        previousGstoreUrl = ENV.GSTORE_BASE_URL;
        previousMossUrl = ENV.MOSS_BASE_URL;
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/document/save", exchange -> {
            exchange.getRequestBody().readAllBytes();
            exchange.sendResponseHeaders(status.get(), -1);
            exchange.close();
        });
        server.start();
        ENV.GSTORE_BASE_URL = "http://127.0.0.1:" + server.getAddress().getPort();
        ENV.MOSS_BASE_URL = "https://example.org";
    }

    @AfterEach
    void stopServer() {
        if (server != null) server.stop(0);
        ENV.GSTORE_BASE_URL = previousGstoreUrl;
        ENV.MOSS_BASE_URL = previousMossUrl;
    }

    @Test
    void acceptsSuccessfulModelWrite() throws Exception {
        var resource = new GstoreResource("https://example.org/repo/header");
        resource.writeModel(ModelFactory.createDefaultModel(), Lang.TURTLE);
    }

    @Test
    void rejectsFailedModelWrite() throws Exception {
        status.set(503);
        var resource = new GstoreResource("https://example.org/repo/header");
        IOException failure = assertThrows(IOException.class,
                () -> resource.writeModel(ModelFactory.createDefaultModel(), Lang.TURTLE));
        assertTrue(failure.getMessage().contains("503"));
    }
}
