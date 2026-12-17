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
import java.util.regex.Matcher;
import java.util.regex.Pattern;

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
class ProjectOwnershipIntegrationTests {
    private static final Pattern ID_PATTERN = Pattern.compile("\"id\"\\s*:\\s*(\\d+)");
    private final HttpClient httpClient = HttpClient.newHttpClient();

    @Value("${local.server.port}")
    private int port;

    @Test
    void transferringProjectOwnershipUpdatesMembershipAndDeveloperQueries() throws Exception {
        long formerOwnerId = createDeveloper("Former Owner");
        long newOwnerId = createDeveloper("New Owner");
        String createBody = projectBody(formerOwnerId, "Ownership transfer test");
        HttpResponse<String> created = request("POST", "/api/v1/projects", createBody);
        assertEquals(201, created.statusCode(), created.body());
        long projectId = responseId(created.body());

        String replaceBody = projectBody(newOwnerId, "Ownership transfer test");
        HttpResponse<String> replaced = request("PUT", "/api/v1/projects/" + projectId, replaceBody);
        assertEquals(200, replaced.statusCode(), replaced.body());
        assertTrue(replaced.body().contains("\"ownerId\":" + newOwnerId));
        assertTrue(replaced.body().contains("\"developerId\":" + formerOwnerId + ",\"role\":\"CONTRIBUTOR\""));
        assertTrue(replaced.body().contains("\"developerId\":" + newOwnerId + ",\"role\":\"OWNER\""));

        HttpResponse<String> formerOwnerProjects =
                request("GET", "/api/v1/projects/developers/" + formerOwnerId);
        HttpResponse<String> newOwnerProjects =
                request("GET", "/api/v1/projects/developers/" + newOwnerId);
        assertEquals(200, formerOwnerProjects.statusCode(), formerOwnerProjects.body());
        assertEquals(200, newOwnerProjects.statusCode(), newOwnerProjects.body());
        assertTrue(formerOwnerProjects.body().contains("\"id\":" + projectId));
        assertTrue(newOwnerProjects.body().contains("\"id\":" + projectId));
    }

    private long createDeveloper(String name) throws Exception {
        String unique = UUID.randomUUID().toString().replace("-", "");
        String body = """
                {
                  "name": "%s",
                  "email": "owner-%s@example.test",
                  "phoneNumber": "+1%d",
                  "bio": "Project ownership test",
                  "yearsOfExperience": 3,
                  "skills": []
                }
                """.formatted(name, unique,
                ThreadLocalRandom.current().nextLong(1_000_000_000L, 10_000_000_000L));
        HttpResponse<String> response = request("POST", "/api/v1/developers", body);
        assertEquals(201, response.statusCode(), response.body());
        return responseId(response.body());
    }

    private String projectBody(long ownerId, String title) {
        return """
                {
                  "projectTitle": "%s",
                  "description": "Transfer ownership between developers",
                  "ownerId": %d,
                  "techStack": ["Java"]
                }
                """.formatted(title, ownerId);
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
        Matcher matcher = ID_PATTERN.matcher(body);
        assertTrue(matcher.find(), "Response has no numeric id: " + body);
        return Long.parseLong(matcher.group(1));
    }
}
