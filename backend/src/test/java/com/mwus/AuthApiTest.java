package com.mwus;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.mwus.entity.User;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Registration, login, bad credentials, logout and invalid input. */
class AuthApiTest extends ApiTestSupport {

    @Test
    void registerCreatesStudentAndStoresBcryptHashOnly() throws Exception {
        String email = uniqueEmail();
        send("POST", "/api/auth/register", null, Map.of(
                "fullName", "Amina Test", "email", email, "password", PASSWORD, "confirmPassword", PASSWORD))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("STUDENT"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist())
                .andExpect(jsonPath("$.password").doesNotExist());

        User saved = userRepository.findByEmailIgnoreCase(email).orElseThrow();
        assertNotEquals(PASSWORD, saved.getPasswordHash());
        assertTrue(saved.getPasswordHash().startsWith("$2"), "should be a BCrypt hash");
    }

    @Test
    void duplicateEmailIsRejected() throws Exception {
        String email = registerStudent();
        send("POST", "/api/auth/register", null, Map.of(
                "fullName", "Again", "email", email.toUpperCase(), "password", PASSWORD, "confirmPassword", PASSWORD))
                .andExpect(status().isConflict());
    }

    @Test
    void invalidRegistrationInputIsRejected() throws Exception {
        // bad email, short password with no digit, mismatched confirmation
        send("POST", "/api/auth/register", null, Map.of(
                "fullName", "X", "email", "not-an-email", "password", "short", "confirmPassword", "other"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.email").exists())
                .andExpect(jsonPath("$.errors.password").exists());

        send("POST", "/api/auth/register", null, Map.of(
                "fullName", "X", "email", uniqueEmail(), "password", PASSWORD, "confirmPassword", PASSWORD + "x"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Password and confirmation do not match."));
    }

    @Test
    void registrationCannotChooseAdminRole() throws Exception {
        String email = uniqueEmail();
        send("POST", "/api/auth/register", null, Map.of(
                "fullName", "Sneaky", "email", email, "password", PASSWORD, "confirmPassword", PASSWORD,
                "role", "ADMIN"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("STUDENT"));
    }

    @Test
    void loginSucceedsAndMeReturnsProfile() throws Exception {
        String email = registerStudent();
        String token = login(email, PASSWORD);
        send("GET", "/api/auth/me", token, null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(email));
    }

    @Test
    void wrongPasswordAndUnknownEmailGiveTheSameGenericError() throws Exception {
        String email = registerStudent();
        send("POST", "/api/auth/login", null, Map.of("email", email, "password", "WrongPass999"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid email or password."));
        send("POST", "/api/auth/login", null, Map.of("email", uniqueEmail(), "password", PASSWORD))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid email or password."));
    }

    @Test
    void protectedEndpointsRequireAToken() throws Exception {
        send("GET", "/api/moods", null, null).andExpect(status().isUnauthorized());
        send("GET", "/api/moods", "totally-invalid-token", null).andExpect(status().isUnauthorized());
    }

    @Test
    void logoutRevokesTheToken() throws Exception {
        String token = studentToken();
        send("GET", "/api/moods", token, null).andExpect(status().isOk());
        send("POST", "/api/auth/logout", token, null).andExpect(status().isNoContent());
        send("GET", "/api/moods", token, null).andExpect(status().isUnauthorized());
    }

    @Test
    void suspendedAccountCannotLogInOrUseOldToken() throws Exception {
        String adminToken = adminToken();
        String email = registerStudent();
        String studentToken = login(email, PASSWORD);
        Long studentId = userRepository.findByEmailIgnoreCase(email).orElseThrow().getId();

        send("PUT", "/api/admin/users/" + studentId + "/status", adminToken, Map.of("status", "SUSPENDED"))
                .andExpect(status().isOk());

        send("GET", "/api/moods", studentToken, null).andExpect(status().isUnauthorized());
        send("POST", "/api/auth/login", null, Map.of("email", email, "password", PASSWORD))
                .andExpect(status().isForbidden());
    }
}
