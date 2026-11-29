package com.monopoly;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "monopoly.bot-delay-ms=10")
@AutoConfigureMockMvc
class AuthApiTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    ObjectMapper json;

    private static String uniqueName(String prefix) {
        return prefix + UUID.randomUUID().toString().substring(0, 6);
    }

    private ResultActions postJson(String url, Object body, String token) throws Exception {
        var req = post(url).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
        if (token != null) req = req.header("Authorization", "Bearer " + token);
        return mvc.perform(req);
    }

    private JsonNode signUp(String username, String password) throws Exception {
        String body = postJson("/api/auth/signup", Map.of("username", username, "password", password, "displayName", "P " + username.substring(0, 3)), null)
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return json.readTree(body);
    }

    @Test
    void signUpLogInMeAndLogOut() throws Exception {
        String name = uniqueName("ann_");
        JsonNode created = signUp(name, "secret123");
        String token = created.get("token").asText();
        assertEquals(name, created.get("user").get("username").asText());

        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value(name))
                .andExpect(jsonPath("$.gamesPlayed").value(0));

        // login is case-insensitive on the username
        postJson("/api/auth/login", Map.of("username", name.toUpperCase(), "password", "secret123"), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty());

        mvc.perform(post("/api/auth/logout").header("Authorization", "Bearer " + token)).andExpect(status().isNoContent());
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token)).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
    }

    @Test
    void validationAndWrongPasswords() throws Exception {
        String name = uniqueName("bob_");
        signUp(name, "secret123");
        postJson("/api/auth/signup", Map.of("username", name, "password", "another1"), null).andExpect(status().isConflict());
        postJson("/api/auth/signup", Map.of("username", "a!", "password", "secret123"), null).andExpect(status().isConflict());
        postJson("/api/auth/signup", Map.of("username", uniqueName("c_"), "password", "123"), null).andExpect(status().isConflict());

        for (int i = 0; i < 5; i++) {
            postJson("/api/auth/login", Map.of("username", name, "password", "wrong-" + i), null).andExpect(status().isUnauthorized());
        }
        // locked for a minute, even with the right password
        postJson("/api/auth/login", Map.of("username", name, "password", "secret123"), null).andExpect(status().isConflict());
        postJson("/api/auth/login", Map.of("username", uniqueName("nobody"), "password", "secret123"), null)
                .andExpect(status().isUnauthorized());
    }

    @Test
    void loggedInPlayersGetStatsAndCanRejoinTheirSeat() throws Exception {
        String ann = signUp(uniqueName("ann_"), "secret123").get("token").asText();
        String bob = signUp(uniqueName("bob_"), "secret123").get("token").asText();

        JsonNode created = json.readTree(postJson("/api/rooms", Map.of("roomName", "Stats", "difficulty", "EASY",
                "humanPlayers", 2, "botMode", "NONE", "playerName", "Ann", "tokenIndex", 0), ann)
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
        String roomId = created.get("roomId").asText();
        JsonNode joined = json.readTree(postJson("/api/rooms/" + roomId + "/join", Map.of("playerName", "Bob", "tokenIndex", 1), bob)
                .andReturn().getResponse().getContentAsString());
        assertTrue(joined.get("room").get("seats").get(1).get("registered").asBoolean());

        mvc.perform(post("/api/rooms/" + roomId + "/start").header("X-Player-Secret", created.get("secret").asText()))
                .andExpect(status().isOk());

        // Bob "joins" again from another device after the start: he gets his own seat back.
        JsonNode again = json.readTree(postJson("/api/rooms/" + roomId + "/join", Map.of("playerName", "Bob", "tokenIndex", 1), bob)
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertEquals(joined.get("secret").asText(), again.get("secret").asText());

        // ...or uses the rejoin endpoint; a stranger has no seat there.
        mvc.perform(post("/api/rooms/" + roomId + "/rejoin").header("Authorization", "Bearer " + bob))
                .andExpect(status().isOk()).andExpect(jsonPath("$.secret").value(joined.get("secret").asText()));
        String carl = signUp(uniqueName("carl_"), "secret123").get("token").asText();
        mvc.perform(post("/api/rooms/" + roomId + "/rejoin").header("Authorization", "Bearer " + carl)).andExpect(status().isForbidden());
        mvc.perform(post("/api/rooms/" + roomId + "/rejoin")).andExpect(status().isUnauthorized());

        // Bob leaves → Ann wins → both accounts get the game counted.
        mvc.perform(post("/api/rooms/" + roomId + "/actions").header("X-Player-Secret", again.get("secret").asText())
                .contentType(MediaType.APPLICATION_JSON).content("{\"type\":\"RESIGN\"}")).andExpect(status().isOk());

        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + ann))
                .andExpect(jsonPath("$.gamesPlayed").value(1)).andExpect(jsonPath("$.wins").value(1));
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + bob))
                .andExpect(jsonPath("$.gamesPlayed").value(1)).andExpect(jsonPath("$.wins").value(0));
    }
}
