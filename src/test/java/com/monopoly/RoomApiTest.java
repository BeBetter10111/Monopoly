package com.monopoly;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "monopoly.bot-delay-ms=10")
@AutoConfigureMockMvc
class RoomApiTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    ObjectMapper json;

    @Test
    void healthIsOk() throws Exception {
        mvc.perform(get("/health")).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("ok"));
    }

    @Test
    void createJoinStartAndPlay() throws Exception {
        String created = mvc.perform(post("/api/rooms").contentType(MediaType.APPLICATION_JSON).content("""
                        {"roomName":"Friday","difficulty":"EASY","humanPlayers":2,"botMode":"AGGRESSIVE",
                         "playerName":"Ann","tokenIndex":0}"""))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.room.status").value("WAITING"))
                .andReturn().getResponse().getContentAsString();
        JsonNode host = json.readTree(created);
        String roomId = host.get("roomId").asText();
        String hostSecret = host.get("secret").asText();

        // token already taken
        mvc.perform(post("/api/rooms/" + roomId + "/join").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"playerName\":\"Bob\",\"tokenIndex\":0}"))
                .andExpect(status().isConflict());

        String joined = mvc.perform(post("/api/rooms/" + roomId + "/join").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"playerName\":\"Bob\",\"tokenIndex\":1}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String guestSecret = json.readTree(joined).get("secret").asText();

        // only the host may start
        mvc.perform(post("/api/rooms/" + roomId + "/start").header("X-Player-Secret", guestSecret))
                .andExpect(status().isForbidden());

        mvc.perform(post("/api/rooms/" + roomId + "/start").header("X-Player-Secret", hostSecret))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PLAYING"))
                .andExpect(jsonPath("$.seats.length()").value(4))
                .andExpect(jsonPath("$.game.tiles.length()").value(40))
                .andExpect(jsonPath("$.game.phase").value("WAITING_ROLL"));

        // guest cannot roll on the host's turn
        mvc.perform(post("/api/rooms/" + roomId + "/actions").header("X-Player-Secret", guestSecret)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"type\":\"ROLL\"}"))
                .andExpect(status().isConflict());

        mvc.perform(post("/api/rooms/" + roomId + "/actions").header("X-Player-Secret", hostSecret)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"type\":\"ROLL\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.game.log").isArray());

        // unknown secret
        mvc.perform(post("/api/rooms/" + roomId + "/actions").header("X-Player-Secret", "nope")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"type\":\"ROLL\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void unknownRoomIs404() throws Exception {
        mvc.perform(get("/api/rooms/ZZZZZZ")).andExpect(status().isNotFound());
    }
}
