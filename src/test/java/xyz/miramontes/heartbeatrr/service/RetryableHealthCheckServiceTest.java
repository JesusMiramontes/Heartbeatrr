package xyz.miramontes.heartbeatrr.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import xyz.miramontes.heartbeatrr.config.RetryConfig;

/** Exercises the real retry policy against a local HTTP server (JDK built-in, no extra deps). */
class RetryableHealthCheckServiceTest {

    private static final int MAX_ATTEMPTS = 3;

    private final AtomicInteger requests = new AtomicInteger();
    private volatile int statusToReturn;
    private HttpServer server;
    private RetryableHealthCheckService service;

    @BeforeEach
    void setUp() throws IOException {
        server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        server.createContext(
                "/",
                exchange -> {
                    requests.incrementAndGet();
                    exchange.sendResponseHeaders(statusToReturn, -1);
                    exchange.close();
                });
        server.start();

        var retryTemplate = new RetryConfig().retryTemplate(MAX_ATTEMPTS, 1);
        service = new RetryableHealthCheckService(retryTemplate, 1_000);
    }

    @AfterEach
    void tearDown() {
        server.stop(0);
    }

    @Test
    void reportsHealthyServiceWithItsStatus() {
        statusToReturn = 200;

        ResponseEntity<String> response = service.checkEndpoint(url());

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(requests).hasValue(1);
    }

    @Test
    void doesNotRetryClientErrors() {
        statusToReturn = 404;

        ResponseEntity<String> response = service.checkEndpoint(url());

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(requests).hasValue(1);
    }

    @Test
    void retriesServerErrorsThenReportsUnavailable() {
        statusToReturn = 500;

        ResponseEntity<String> response = service.checkEndpoint(url());

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
        assertThat(requests).hasValue(MAX_ATTEMPTS);
    }

    @Test
    void reportsUnreachableServiceAsUnavailable() throws IOException {
        int closedPort;
        try (ServerSocket socket = new ServerSocket(0)) {
            closedPort = socket.getLocalPort();
        }

        ResponseEntity<String> response =
                service.checkEndpoint("http://localhost:" + closedPort + "/");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
    }

    private String url() {
        return "http://localhost:" + server.getAddress().getPort() + "/";
    }
}
