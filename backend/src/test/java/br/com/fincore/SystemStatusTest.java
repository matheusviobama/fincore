package br.com.fincore;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class SystemStatusTest {
    @LocalServerPort
    int port;

    @Autowired
    JdbcTemplate database;

    @Test
    void servesStatusAndAppliesMigration() throws Exception {
        try (var client = HttpClient.newHttpClient()) {
            var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/api/v1/system/status")).build();
            var response = client.send(request, HttpResponse.BodyHandlers.ofString());
            assertThat(response.statusCode()).isEqualTo(200);
            assertThat(response.body()).contains("\"application\":\"FinCore\"", "\"status\":\"UP\"", "\"databaseAvailable\":true");

            var missing = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/api/v1/unknown")).build();
            var error = client.send(missing, HttpResponse.BodyHandlers.ofString());
            assertThat(error.statusCode()).isEqualTo(404);
            assertThat(error.headers().firstValue("Content-Type")).hasValueSatisfying(value ->
                    assertThat(value).startsWith("application/problem+json"));
        }

        assertThat(database.queryForObject(
                "SELECT metadata_value FROM system_metadata WHERE metadata_key = 'schema'", String.class))
                .isEqualTo("foundation");
    }
}
