package br.com.panelward;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

@ActiveProfiles("test")
@Import(PostgresTestConfiguration.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public class StatusEndpointTest {
    @LocalServerPort
    private int port;

    @Test
    void returnsApplicationStatus() throws Exception {

        var request = HttpRequest.newBuilder()
                .uri(URI.create(
                        "http://127.0.0.1:" + port + "/api/status"))
                .GET()
                .build();

        try (var client = HttpClient.newHttpClient()) {
            var response = client.send(
                    request,
                    HttpResponse.BodyHandlers.ofString());

            assertThat(response.statusCode())
                    .isEqualTo(200);

            assertThat(response.headers()
                    .firstValue("Content-Type"))
                    .hasValueSatisfying(value -> assertThat(value)
                            .startsWith("application/json"));
        }
    }
}
