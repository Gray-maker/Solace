package com.mwus;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Peer support (anonymity, replies, reports, moderation) and wellness resource management. */
class PeerAndResourceApiTest extends ApiTestSupport {

    @Test
    void postsShowAliasButNeverRealNameOrEmail() throws Exception {
        String email = registerStudent();
        String token = login(email, PASSWORD);
        String body = send("POST", "/api/peer/posts", token, Map.of("title", "Feeling stressed", "content", "Anyone else?"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.alias").exists())
                .andExpect(jsonPath("$.mine").value(true))
                .andReturn().getResponse().getContentAsString();
        assertFalse(body.contains(email));
        assertFalse(body.contains("Test Student"));

        String list = send("GET", "/api/peer/posts", token, null).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertFalse(list.contains(email));
        assertFalse(list.contains("Test Student"));
        assertFalse(list.contains("userId"));
    }

    @Test
    void repliesAreVisibleToOthersAndMineFlagIsPerViewer() throws Exception {
        String alice = studentToken();
        String bob = studentToken();
        long postId = read(send("POST", "/api/peer/posts", alice, Map.of("title", "Hello", "content", "First post")))
                .get("id").asLong();

        send("POST", "/api/peer/posts/" + postId + "/replies", bob, Map.of("content", "You're not alone"))
                .andExpect(status().isCreated());

        JsonNode asAlice = read(send("GET", "/api/peer/posts/" + postId, alice, null));
        assertEquals(1, asAlice.get("replies").size());
        assertTrue(asAlice.get("mine").asBoolean());
        assertFalse(asAlice.get("replies").get(0).get("mine").asBoolean());
    }

    @Test
    void invalidAndUnkindContentIsRejected() throws Exception {
        String token = studentToken();
        send("POST", "/api/peer/posts", token, Map.of("title", "", "content", "x")).andExpect(status().isBadRequest());
        send("POST", "/api/peer/posts", token, Map.of("title", "Rude", "content", "you should die"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void reportingAndModerationFlow() throws Exception {
        String author = studentToken();
        String reporter = studentToken();
        String admin = adminToken();

        long postId = read(send("POST", "/api/peer/posts", author, Map.of("title", "Questionable", "content", "Some content")))
                .get("id").asLong();

        send("POST", "/api/peer/posts/" + postId + "/report", reporter, Map.of("reason", "Looks inappropriate"))
                .andExpect(status().isCreated());
        // reporting twice is blocked
        send("POST", "/api/peer/posts/" + postId + "/report", reporter, Map.of("reason", "Looks inappropriate"))
                .andExpect(status().isConflict());
        // students can't read reports
        send("GET", "/api/admin/reports", reporter, null).andExpect(status().isForbidden());

        JsonNode reports = read(send("GET", "/api/admin/reports?status=OPEN", admin, null).andExpect(status().isOk()));
        assertEquals(1, reports.size());
        long reportId = reports.get(0).get("id").asLong();

        send("PUT", "/api/admin/reports/" + reportId + "/resolve", admin, Map.of("action", "HIDE_POST"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTION_TAKEN"));

        // hidden post disappears for students
        send("GET", "/api/peer/posts/" + postId, author, null).andExpect(status().isNotFound());
        send("GET", "/api/peer/posts", author, null).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void adminCanCreateEditAndDeleteResources_studentsCanOnlyRead() throws Exception {
        String admin = adminToken();
        String student = studentToken();

        long id = read(send("POST", "/api/admin/resources", admin, Map.of(
                "title", "Sleep basics", "category", "SLEEP_HABITS",
                "description", "Short intro", "content", "Keep a regular schedule.")))
                .get("id").asLong();

        send("GET", "/api/resources", student, null).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
        send("GET", "/api/resources?category=SELF_CARE", student, null).andExpect(jsonPath("$.length()").value(0));

        send("PUT", "/api/admin/resources/" + id, admin, Map.of(
                "title", "Sleep basics v2", "category", "SLEEP_HABITS", "description", "Updated", "content", "More text"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Sleep basics v2"));

        send("PUT", "/api/admin/resources/" + id, student, Map.of(
                "title", "x", "category", "SLEEP_HABITS", "description", "x", "content", "x")).andExpect(status().isForbidden());
        send("DELETE", "/api/admin/resources/" + id, student, null).andExpect(status().isForbidden());

        send("DELETE", "/api/admin/resources/" + id, admin, null).andExpect(status().isNoContent());
        send("GET", "/api/resources/" + id, student, null).andExpect(status().isNotFound());
    }

    @Test
    void invalidResourceInputIsRejected() throws Exception {
        String admin = adminToken();
        send("POST", "/api/admin/resources", admin, Map.of("title", "", "category", "NOPE", "description", "d", "content", "c"))
                .andExpect(status().isBadRequest());
    }
}
