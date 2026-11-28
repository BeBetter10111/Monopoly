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

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {"monopoly.bot-delay-ms=10", "monopoly.turn-seconds=1", "monopoly.away-turn-seconds=1"})
@AutoConfigureMockMvc
class ChatApiTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    ObjectMapper json;

    private JsonNode createRoom(int humans) throws Exception {
        String body = mvc.perform(post("/api/rooms").contentType(MediaType.APPLICATION_JSON).content("""
                        {"roomName":"Chat","difficulty":"EASY","humanPlayers":%d,"botMode":"CONSERVATIVE",
                         "playerName":"Ann","tokenIndex":0}""".formatted(humans)))
                .andReturn().getResponse().getContentAsString();
        return json.readTree(body);
    }

    private ResultActions say(String roomId, String secret, String text) throws Exception {
        return mvc.perform(post("/api/rooms/" + roomId + "/chat").header("X-Player-Secret", secret)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(java.util.Map.of("text", text))));
    }

    @Test
    void playersCanChatInTheLobby() throws Exception {
        JsonNode host = createRoom(2);
        String roomId = host.get("roomId").asText();
        String secret = host.get("secret").asText();

        say(roomId, secret, "  hello    everyone  ")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.chat.length()").value(1))
                .andExpect(jsonPath("$.chat[0].text").value("hello everyone"))
                .andExpect(jsonPath("$.chat[0].name").value("Ann"));

        say(roomId, secret, "too fast").andExpect(status().isConflict());     // rate limit
        say(roomId, secret, "   ").andExpect(status().isBadRequest());        // blank
        say(roomId, secret, "x".repeat(201)).andExpect(status().isBadRequest()); // too long
        say(roomId, "not-a-player", "hi").andExpect(status().isForbidden());  // spectators cannot chat
    }

    @Test
    void chattingDoesNotStopTheTurnTimer() throws Exception {
        JsonNode host = createRoom(1);
        String roomId = host.get("roomId").asText();
        String secret = host.get("secret").asText();
        mvc.perform(post("/api/rooms/" + roomId + "/start").header("X-Player-Secret", secret)).andExpect(status().isOk());

        // Keep chatting during our own (idle) turn: the server must still play it when time runs out.
        boolean autoPlayed = false;
        long until = System.currentTimeMillis() + 10_000;
        while (System.currentTimeMillis() < until && !autoPlayed) {
            say(roomId, secret, "still here?");
            Thread.sleep(750);
            String log = mvc.perform(get("/api/rooms/" + roomId)).andReturn().getResponse().getContentAsString();
            autoPlayed = log.contains("ran out of time");
        }
        assertTrue(autoPlayed);
    }
}
