package com.devconnect.DevConnect;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDateTime;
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
class DevConnectApplicationTests {
    private static final Pattern ID_PATTERN = Pattern.compile("\"id\"\\s*:\\s*(\\d+)");
    private final HttpClient httpClient = HttpClient.newHttpClient();

    @Value("${local.server.port}")
    private int port;

    private String email;
    private String phoneNumber;

    @BeforeEach
    void setUp() {
        String unique = UUID.randomUUID().toString().replace("-", "");
        email = "dev-" + unique + "@example.test";
        phoneNumber = "+1" + ThreadLocalRandom.current().nextLong(1_000_000_000L, 10_000_000_000L);
    }

    @Test
    void developerCrudSearchConflictsAndPatchSemantics() throws Exception {
        String createBody = """
                {
                  "name": "Alex Rivera",
                  "email": "%s",
                  "phoneNumber": "%s",
                  "bio": "Backend engineer",
                  "yearsOfExperience": 5,
                  "githubUrl": "https://github.com/alex",
                  "skills": ["Java"]
                }
                """.formatted(email, phoneNumber);
        HttpResponse<String> created = request("POST", "/api/v1/developers", createBody);
        assertEquals(201, created.statusCode(), created.body());
        long developerId = responseId(created.body());
        assertTrue(created.body().contains("\"phoneNumber\":\"" + phoneNumber + "\""));
        assertTrue(created.body().contains("\"skills\":[\"Java\"]"));
        HttpResponse<String> retrieved = request("GET", "/api/v1/developers/" + developerId, null);
        assertEquals(200, retrieved.statusCode());
        LocalDateTime createdAt = jsonDateTime(retrieved.body(), "createdAt");
        assertEquals(200, request("GET", "/api/v1/developers", null).statusCode());

        String putBody = """
                {
                  "name": "Alex Rivera",
                  "email": "%s",
                  "phoneNumber": "%s",
                  "bio": "Senior backend engineer",
                  "yearsOfExperience": 6,
                  "githubUrl": null,
                  "linkedInUrl": null,
                  "skills": ["Java", "Spring"]
                }
                """.formatted(email, phoneNumber);
        HttpResponse<String> replaced = request("PUT", "/api/v1/developers/" + developerId, putBody);
        assertEquals(200, replaced.statusCode(), replaced.body());
        assertTrue(replaced.body().contains("\"bio\":\"Senior backend engineer\""));
        assertEquals(createdAt, jsonDateTime(replaced.body(), "createdAt"));

        HttpResponse<String> patched = request(
                "PATCH", "/api/v1/developers/" + developerId, "{\"bio\":\"PATCH bio\"}");
        assertEquals(200, patched.statusCode(), patched.body());
        assertTrue(patched.body().contains("\"bio\":\"PATCH bio\""));
        assertTrue(patched.body().contains("\"email\":\"" + email + "\""));
        assertTrue(patched.body().contains("\"skills\":[\"Java\",\"Spring\"]"));
        assertEquals(400, request(
                "PATCH", "/api/v1/developers/" + developerId, "{\"name\":null}").statusCode());
        assertEquals(200, request(
                "PATCH", "/api/v1/developers/" + developerId, "{\"githubUrl\":null}").statusCode());

        assertEquals(200, request("GET", "/api/v1/developers/search?skill=Java", null).statusCode());
        HttpResponse<String> noSkillMatch = request(
                "GET", "/api/v1/developers/search?skill=Nonexistent-" + UUID.randomUUID(), null);
        assertEquals(200, noSkillMatch.statusCode());
        assertEquals("[]", noSkillMatch.body());
        HttpResponse<String> cleared = request(
                "PATCH", "/api/v1/developers/" + developerId, "{\"yearsOfExperience\":null,\"skills\":[]}");
        assertEquals(200, cleared.statusCode(), cleared.body());
        assertTrue(cleared.body().contains("\"skills\":[]"));
        assertEquals(400, request(
                "PATCH", "/api/v1/developers/" + developerId, "{\"unsupportedField\":true}").statusCode());
        assertEquals(404, request("GET", "/api/v1/developers/999999999", null).statusCode());
        assertEquals(409, request("POST", "/api/v1/developers", createBody).statusCode());
    }

    @Test
    void projectCrudSearchAndDeveloperRelationship() throws Exception {
        String developerBody = """
                {
                  "name": "Project Owner",
                  "email": "%s",
                  "phoneNumber": "%s",
                  "bio": "Project owner",
                  "yearsOfExperience": 4,
                  "skills": ["Java"]
                }
                """.formatted(email, phoneNumber);
        HttpResponse<String> developer = request("POST", "/api/v1/developers", developerBody);
        assertEquals(201, developer.statusCode(), developer.body());
        long developerId = responseId(developer.body());

        String projectBody = projectBody(developerId, "DevConnect API", "Developer collaboration", "Java");
        HttpResponse<String> created = request("POST", "/api/v1/projects", projectBody);
        assertEquals(201, created.statusCode(), created.body());
        long projectId = responseId(created.body());
        assertTrue(created.body().contains("\"ownerId\":" + developerId));
        assertTrue(created.body().contains("\"developerId\":" + developerId));
        assertTrue(created.body().contains("\"role\":\"OWNER\""));
        HttpResponse<String> retrieved = request("GET", "/api/v1/projects/" + projectId, null);
        assertEquals(200, retrieved.statusCode());
        LocalDateTime createdAt = jsonDateTime(retrieved.body(), "createdAt");
        assertEquals(200, request("GET", "/api/v1/projects", null).statusCode());
        assertEquals(200, request("GET", "/api/v1/projects/developers/" + developerId, null).statusCode());

        String putBody = projectBody(developerId, "DevConnect API v2", "Full replacement", "Kotlin");
        HttpResponse<String> replaced = request("PUT", "/api/v1/projects/" + projectId, putBody);
        assertEquals(200, replaced.statusCode(), replaced.body());
        assertTrue(replaced.body().contains("\"projectTitle\":\"DevConnect API v2\""));
        assertEquals(createdAt, jsonDateTime(replaced.body(), "createdAt"));

        HttpResponse<String> patched = request(
                "PATCH", "/api/v1/projects/" + projectId, "{\"description\":\"Partial update\"}");
        assertEquals(200, patched.statusCode(), patched.body());
        assertTrue(patched.body().contains("\"description\":\"Partial update\""));
        assertTrue(patched.body().contains("\"projectTitle\":\"DevConnect API v2\""));
        assertTrue(patched.body().contains("\"ownerId\":" + developerId));
        assertEquals(400, request(
                "PATCH", "/api/v1/projects/" + projectId, "{\"description\":null}").statusCode());
        assertEquals(200, request(
                "PATCH", "/api/v1/projects/" + projectId, "{\"githubUrl\":null}").statusCode());
        HttpResponse<String> cleared = request(
                "PATCH", "/api/v1/projects/" + projectId, "{\"techStack\":[]}");
        assertEquals(200, cleared.statusCode(), cleared.body());
        assertTrue(cleared.body().contains("\"techStack\":[]"));
        assertEquals(400, request(
                "PATCH", "/api/v1/projects/" + projectId, "{\"unsupportedField\":true}").statusCode());

        assertEquals(200, request("GET", "/api/v1/projects/search?skill=Kotlin", null).statusCode());
        HttpResponse<String> noProjectMatch = request(
                "GET", "/api/v1/projects/search?skill=Nonexistent-" + UUID.randomUUID(), null);
        assertEquals(200, noProjectMatch.statusCode());
        assertEquals("[]", noProjectMatch.body());
        assertEquals(404, request("GET", "/api/v1/projects/999999999", null).statusCode());
        assertEquals(404, request("GET", "/api/v1/projects/developers/999999999", null).statusCode());
        assertEquals(404, request("POST", "/api/v1/projects",
                projectBody(999999999L, "Invalid owner project", "Description", "Java")).statusCode());
    }

    @Test
    void healthAndOpenApiEndpointsAreAvailable() throws Exception {
        HttpResponse<String> health = request("GET", "/health", null);
        assertEquals(200, health.statusCode(), health.body());
        assertTrue(health.body().contains("HEALTHY"));

        HttpResponse<String> openApi = request("GET", "/v3/api-docs", null);
        assertEquals(200, openApi.statusCode(), openApi.body());
        assertTrue(openApi.body().contains("\"/api/v1/developers\""));
        assertTrue(openApi.body().contains("\"/api/v1/projects\""));
    }

    private HttpResponse<String> request(String method, String path, String body)
            throws IOException, InterruptedException {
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

    private String projectBody(long ownerId, String title, String description, String skill) {
        return """
                {
                  "projectTitle": "%s",
                  "description": "%s",
                  "ownerId": %d,
                  "techStack": ["%s"],
                  "githubUrl": "https://github.com/example/devconnect"
                }
                """.formatted(title, description, ownerId, skill);
    }

    private long responseId(String body) {
        Matcher matcher = ID_PATTERN.matcher(body);
        assertTrue(matcher.find(), "Response has no numeric id: " + body);
        return Long.parseLong(matcher.group(1));
    }

    private String jsonString(String body, String property) {
        Pattern pattern = Pattern.compile("\"" + Pattern.quote(property) + "\"\\s*:\\s*\"([^\"]*)\"");
        Matcher matcher = pattern.matcher(body);
        assertTrue(matcher.find(), "Response has no " + property + ": " + body);
        return matcher.group(1);
    }

    private LocalDateTime jsonDateTime(String body, String property) {
        return LocalDateTime.parse(jsonString(body, property));
    }
}
