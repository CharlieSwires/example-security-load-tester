package com.charliestenacity.loadtest;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public final class LoadEngineSelfTest {
    public static void main(String[] args) throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/ExampleSecurity/health", LoadEngineSelfTest::healthy);
        server.createContext("/ExampleSecurity/api/login", LoadEngineSelfTest::throttledLogin);
        server.start();
        try {
            List<LoadSample> samples = new CopyOnWriteArrayList<>();
            LoadEngine.Config config = new LoadEngine.Config(
                    "http://127.0.0.1:" + server.getAddress().getPort() + "/ExampleSecurity",
                    "", new char[0], List.of("/health"), 2, 2, 0, 20, 10);
            new LoadEngine(config, samples::add, System.out::println).run();
            Statistics stats = Statistics.from(samples, 2_000);
            if (stats.total() == 0 || stats.failures() != 0 || stats.throttled() != 0 || stats.p95() < 0) {
                throw new AssertionError("Unexpected statistics: " + stats);
            }

            Statistics classified = Statistics.from(List.of(
                    new LoadSample(1, "/api/me", 200, 10, null),
                    new LoadSample(2, "/api/me", 429, 11, null),
                    new LoadSample(3, "/api/me", 500, 12, null),
                    new LoadSample(4, "/api/me", 0, 13, "ConnectException")
            ), 1_000);
            if (classified.successes() != 1 || classified.throttled() != 1
                    || classified.httpFailures() != 1 || classified.transportFailures() != 1
                    || classified.failures() != 2) {
                throw new AssertionError("Unexpected status classification: " + classified);
            }

            List<LoadSample> loginSamples = new CopyOnWriteArrayList<>();
            LoadEngine.Config loginConfig = new LoadEngine.Config(
                    "http://127.0.0.1:" + server.getAddress().getPort() + "/ExampleSecurity",
                    "Test", "password".toCharArray(), List.of("/api/me"), 1, 1, 0, 20, 0);
            new LoadEngine(loginConfig, loginSamples::add, System.out::println).run();
            Statistics loginStats = Statistics.from(loginSamples, 1_000);
            if (loginStats.total() != 1 || loginStats.throttled() != 1
                    || !"/api/login".equals(loginSamples.get(0).endpoint())) {
                throw new AssertionError("Login throttling was not counted: " + loginStats);
            }
            System.out.println("LoadEngineSelfTest passed: " + stats.total() + " requests, p95=" + stats.p95() + " ms");
        } finally {
            server.stop(0);
        }
    }

    private static void healthy(HttpExchange exchange) throws java.io.IOException {
        byte[] body = "{\"status\":\"UP\"}".getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(200, body.length);
        exchange.getResponseBody().write(body);
        exchange.close();
    }

    private static void throttledLogin(HttpExchange exchange) throws java.io.IOException {
        byte[] body = "{\"error\":\"Too many requests\"}".getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(429, body.length);
        exchange.getResponseBody().write(body);
        exchange.close();
    }
}

