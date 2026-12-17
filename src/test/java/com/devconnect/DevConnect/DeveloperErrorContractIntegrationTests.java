package com.devconnect.DevConnect;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "spring.datasource.url=jdbc:h2:mem:devconnect;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
                "spring.datasource.driver-class-name=org.h2.Driver",
                "spring.datasource.username=sa",
                "spring.datasource.password=",
                "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
                "spring.jpa.hibernate.ddl-auto=create-drop"
        })
class DeveloperErrorContractIntegrationTests {
    private final HttpClient httpClient = HttpClient.newHttpClient();

    @Value("${local.server.port}")
    private int port;

    @Test
    void invalidPatchAndDuplicateIdentityReturnErrorsWithoutChangingPersistedData() throws Exception {
        String email = "error-contract-" + UUID.randomUUID() + "@example.test";
        String phoneNumber = "+1" + ThreadLocalRandom.current()
                .nextLong(1_000_000_000L, 10_000_000_000L);
        String body = """
                {
                  "name": "Error Contract Developer",
                  "email": "%s",
                  "phoneNumber": "%s",
                  "bio": "Original bio",
                  "yearsOfExperience": 4,
                  "skills": ["Java"]
                }
                """.formatted(email, phoneNumber);
        HttpResponse<String> created = request("POST", "/api/v1/developers", body);
        assertEquals(201, created.statusCode(), created.body());
        long id = responseId(created.body());

        HttpResponse<String> rejectedPatch = request(
                "PATCH", "/api/v1/developers/" + id, "{\"name\":null}");
        assertEquals(400, rejectedPatch.statusCode(), rejectedPatch.body());
        HttpResponse<String> readBack = request("GET", "/api/v1/developers/" + id);
        assertEquals(200, readBack.statusCode(), readBack.body());
        assertTrue(readBack.body().contains("\"name\":\"Error Contract Developer\""));
        assertTrue(readBack.body().contains("\"bio\":\"Original bio\""));

        String duplicateBody = body.replace(phoneNumber, "+15555550199");
        HttpResponse<String> duplicate = request("POST", "/api/v1/developers", duplicateBody);
        assertEquals(409, duplicate.statusCode(), duplicate.body());
    }

    private HttpResponse<String> request(String method, String path) throws Exception {
        return request(method, path, null);
    }

    private HttpResponse<String> request(String method, String path, String body) throws Exception {
        HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + path));
        if (body == null) {
            builder.method(method, HttpRequest.BodyPublishers.noBody());
        } else {
            builder.header("Content-Type", "application/json")
                    .method(method, HttpRequest.BodyPublishers.ofString(body));
        }
        return httpClient.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    private long responseId(String body) {
        int idStart = body.indexOf("\"id\":");
        assertTrue(idStart >= 0, "Response has no id: " + body);
        int numberStart = idStart + "\"id\":".length();
        int numberEnd = numberStart;
        while (numberEnd < body.length() && Character.isDigit(body.charAt(numberEnd))) {
            numberEnd++;
        }
        return Long.parseLong(body.substring(numberStart, numberEnd));
    }
}
