package com.training.userregistration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.*;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.web.servlet.context.ServletWebServerApplicationContext;
import java.net.URI;
import java.net.http.*;

import static org.junit.jupiter.api.Assertions.*;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class UserApiTest {
    private ServletWebServerApplicationContext app;
    private final HttpClient client = HttpClient.newHttpClient();
    private final ObjectMapper mapper = new ObjectMapper();
    private String base;

    @BeforeAll
    void start() {
        app = (ServletWebServerApplicationContext) SpringApplication.run(
                UserRegistrationApplication.class, "--server.port=0");
        base = "http://127.0.0.1:" + app.getWebServer().getPort();
    }

    @AfterAll
    void stop() {
        if (app != null) app.close();
        client.close();
    }

    private JsonNode request(String method, String path, String body, int expected) throws Exception {
        var req = HttpRequest.newBuilder(URI.create(base + path))
                .header("Content-Type", "application/json")
                .method(method, HttpRequest.BodyPublishers.ofString(body)).build();
        var res = client.send(req, HttpResponse.BodyHandlers.ofString());
        assertEquals(expected, res.statusCode(), res.body());
        return mapper.readTree(res.body());
    }

    @Test
    void registrationAndProfileChanges() throws Exception {
        String users = "/api/users";
        String profile = """
                {"firstName":"Anu","lastName":"K","email":"Anu@example.com","mobileNumber":"9876543210"}
                """.trim();
        String registration = profile.replace("}", ",\"password\":\"DemoOnly123!\"}");
        JsonNode data = request("POST", users + "/register", registration, 201).get("data");
        assertEquals("anu@example.com", data.get("email").asText());
        assertFalse(data.has("password"));
        assertFalse(data.has("passwordHash"));
        String path = users + "/" + data.get("id").asInt();
        request("POST", users + "/register", registration.replace("Anu@", "anu@"), 409);
        assertEquals(data, request("GET", users, "", 200).get("data").get(0));
        assertEquals(data, request("GET", path, "", 200).get("data"));
        request("PUT", path, profile.replace("Anu", "Priya"), 200);
        assertEquals("Priya", request("GET", path, "", 200).at("/data/firstName").asText());
        request("DELETE", path, "", 200);
        request("GET", path, "", 404);
    }

    @Test
    void invalidRegistration() throws Exception {
        var errors = request("POST", "/api/users/register", "{}", 400).get("validationErrors");
        assertEquals(5, errors.size());
    }

    @Test
    void documentation() throws Exception {
        assertTrue(request("GET", "/v3/api-docs", "", 200).get("paths").has("/api/users/register"));
        var req = HttpRequest.newBuilder(URI.create(base + "/swagger-ui/index.html")).build();
        assertEquals(200, client.send(req, HttpResponse.BodyHandlers.discarding()).statusCode());
    }
}
