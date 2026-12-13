package com.mwus;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Mood and journal creation/retrieval, plus proof that users cannot see each other's data. */
class DataIsolationAndRolesTest extends ApiTestSupport {

    @Test
    void moodCanBeCreatedAndListed() throws Exception {
        String token = studentToken();
        send("POST", "/api/moods", token, Map.of("mood", "ANXIOUS", "description", "Exam week"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.mood").value("ANXIOUS"));
        send("GET", "/api/moods", token, null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].description").value("Exam week"));
    }

    @Test
    void invalidMoodIsRejected() throws Exception {
        String token = studentToken();
        send("POST", "/api/moods", token, Map.of("mood", "ECSTATIC")).andExpect(status().isBadRequest());
        send("POST", "/api/moods", token, Map.of("description", "no mood given")).andExpect(status().isBadRequest());
        send("POST", "/api/moods", token, Map.of("mood", "HAPPY", "recordedAt", "2999-01-01T10:00:00"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void journalCrudWorksForTheOwner() throws Exception {
        String token = studentToken();
        JsonNode created = read(send("POST", "/api/journal", token, Map.of("title", "Day 1", "content", "Felt okay.")));
        long id = created.get("id").asLong();

        send("PUT", "/api/journal/" + id, token, Map.of("title", "Day 1 (edited)", "content", "Felt better."))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Day 1 (edited)"));
        send("GET", "/api/journal", token, null).andExpect(jsonPath("$.length()").value(1));
        send("DELETE", "/api/journal/" + id, token, null).andExpect(status().isNoContent());
        send("GET", "/api/journal/" + id, token, null).andExpect(status().isNotFound());
    }

    @Test
    void invalidJournalInputIsRejected() throws Exception {
        String token = studentToken();
        send("POST", "/api/journal", token, Map.of("title", "", "content", "")).andExpect(status().isBadRequest());
    }

    @Test
    void usersCannotSeeOrChangeEachOthersJournalOrMoods() throws Exception {
        String alice = studentToken();
        String bob = studentToken();

        long aliceEntry = read(send("POST", "/api/journal", alice,
                Map.of("title", "Private", "content", "Alice's secret thoughts"))).get("id").asLong();
        long aliceMood = read(send("POST", "/api/moods", alice, Map.of("mood", "SAD"))).get("id").asLong();

        // Bob's lists are empty
        send("GET", "/api/journal", bob, null).andExpect(jsonPath("$.length()").value(0));
        send("GET", "/api/moods", bob, null).andExpect(jsonPath("$.length()").value(0));

        // Bob cannot read, edit or delete Alice's items by guessing ids (404, same as "does not exist")
        send("GET", "/api/journal/" + aliceEntry, bob, null).andExpect(status().isNotFound());
        send("PUT", "/api/journal/" + aliceEntry, bob, Map.of("title", "Hacked", "content", "x")).andExpect(status().isNotFound());
        send("DELETE", "/api/journal/" + aliceEntry, bob, null).andExpect(status().isNotFound());
        send("DELETE", "/api/moods/" + aliceMood, bob, null).andExpect(status().isNotFound());

        // Alice's data is intact
        send("GET", "/api/journal/" + aliceEntry, alice, null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Private"));
    }

    @Test
    void studentsCannotUseAdminEndpoints() throws Exception {
        String student = studentToken();
        send("GET", "/api/admin/stats", student, null).andExpect(status().isForbidden());
        send("GET", "/api/admin/users", student, null).andExpect(status().isForbidden());
        send("POST", "/api/admin/resources", student, Map.of(
                "title", "T", "category", "SELF_CARE", "description", "d", "content", "c")).andExpect(status().isForbidden());
        send("GET", "/api/admin/stats", null, null).andExpect(status().isUnauthorized());
    }

    @Test
    void adminStatsContainCountsOnlyNeverPrivateContent() throws Exception {
        String student = studentToken();
        send("POST", "/api/journal", student, Map.of("title", "Secret title", "content", "Secret body"));
        String admin = adminToken();

        String body = send("GET", "/api/admin/stats", admin, null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalJournalEntries").value(1))
                .andReturn().getResponse().getContentAsString();
        assertFalse(body.contains("Secret"));
    }

    @Test
    void passwordChangeRequiresCurrentPasswordAndSignsOut() throws Exception {
        String email = registerStudent();
        String token = login(email, PASSWORD);
        send("PUT", "/api/profile/password", token, Map.of(
                "currentPassword", "WrongOne123", "newPassword", "NewPassw0rd1", "confirmPassword", "NewPassw0rd1"))
                .andExpect(status().isBadRequest());
        send("PUT", "/api/profile/password", token, Map.of(
                "currentPassword", PASSWORD, "newPassword", "NewPassw0rd1", "confirmPassword", "NewPassw0rd1"))
                .andExpect(status().isNoContent());
        send("GET", "/api/moods", token, null).andExpect(status().isUnauthorized());
        assertNotNull(login(email, "NewPassw0rd1"));
    }
}
