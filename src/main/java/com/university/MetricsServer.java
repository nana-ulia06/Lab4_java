package com.university;

import com.sun.net.httpserver.HttpServer;
import io.micrometer.prometheusmetrics.PrometheusMeterRegistry;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

public class MetricsServer {

    private final HttpServer server;

    public MetricsServer(PrometheusMeterRegistry registry) throws IOException {

        server = HttpServer.create(new InetSocketAddress(8080), 0);

        server.createContext("/metrics", exchange -> {

            String response = registry.scrape();

            byte[] responseBytes =
                    response.getBytes(StandardCharsets.UTF_8);

            exchange.getResponseHeaders().set(
                    "Content-Type",
                    "text/plain; version=0.0.4; charset=utf-8"
            );

            exchange.sendResponseHeaders(200, responseBytes.length);

            try (var output = exchange.getResponseBody()) {
                output.write(responseBytes);
            }
        });

        server.setExecutor(null);
    }

    public void start() {
        server.start();
        System.out.println("Metrics endpoint: http://localhost:8080/metrics");
    }

    public void stop() {
        server.stop(0);
    }
}