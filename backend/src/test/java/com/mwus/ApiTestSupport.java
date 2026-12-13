package com.mwus;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mwus.entity.*;
import com.mwus.repository.UserRepository;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

/**
 * Shared helpers for the API tests. Each test runs inside a transaction that is rolled back afterwards,
 * so tests do not affect each other.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
public abstract class ApiTestSupport {

    protected static final String PASSWORD = "Passw0rd123";

    @Autowired protected MockMvc mvc;
    @Autowired protected ObjectMapper json;
    @Autowired protected UserRepository userRepository;
    @Autowired protected PasswordEncoder encoder;

    protected String uniqueEmail() {
        return "user-" + UUID.randomUUID().toString().substring(0, 8) + "@example.test";
    }

    /** Registers a student through the real API and returns the email. */
    protected String registerStudent() throws Exception {
        String email = uniqueEmail();
        send("POST", "/api/auth/register", null, Map.of(
                "fullName", "Test Student", "email", email, "password", PASSWORD, "confirmPassword", PASSWORD))
                .andReturn();
        return email;
    }

    /** Registers a student and logs in; returns the bearer token. */
    protected String studentToken() throws Exception {
        return login(registerStudent(), PASSWORD);
    }

    /** Creates an admin directly in the database (public registration can never create admins). */
    protected String adminToken() throws Exception {
        User admin = new User();
        admin.setFullName("Test Admin");
        admin.setEmail(uniqueEmail());
        admin.setPasswordHash(encoder.encode(PASSWORD));
        admin.setRole(Role.ADMIN);
        admin.setAccountStatus(AccountStatus.ACTIVE);
        admin.setAnonymousAlias("Admin-" + UUID.randomUUID().toString().substring(0, 8));
        userRepository.save(admin);
        return login(admin.getEmail(), PASSWORD);
    }

    protected String login(String email, String password) throws Exception {
        String body = send("POST", "/api/auth/login", null, Map.of("email", email, "password", password))
                .andReturn().getResponse().getContentAsString();
        return json.readTree(body).get("token").asText();
    }

    protected ResultActions send(String method, String path, String token, Object body) throws Exception {
        var req = switch (method) {
            case "POST" -> post(path);
            case "PUT" -> put(path);
            case "DELETE" -> delete(path);
            default -> get(path);
        };
        if (token != null) req.header("Authorization", "Bearer " + token);
        if (body != null) req.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
        return mvc.perform(req);
    }

    protected JsonNode read(ResultActions result) throws Exception {
        return json.readTree(result.andReturn().getResponse().getContentAsString());
    }
}
