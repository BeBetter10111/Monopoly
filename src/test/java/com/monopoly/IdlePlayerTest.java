package com.monopoly;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** A human who never acts must not block the table: the server plays their turns and marks them away. */
@SpringBootTest(properties = {
        "monopoly.bot-delay-ms=10",
        "monopoly.auction-seconds=1",
        "monopoly.turn-seconds=1",
        "monopoly.away-turn-seconds=1"})
@AutoConfigureMockMvc
class IdlePlayerTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    ObjectMapper json;

    private JsonNode room(String id) throws Exception {
        return json.readTree(mvc.perform(get("/api/rooms/" + id)).andReturn().getResponse().getContentAsString());
    }

    @Test
    void idlePlayerIsAutoPlayedThenMarkedAway() throws Exception {
        String created = mvc.perform(post("/api/rooms").contentType(MediaType.APPLICATION_JSON).content("""
                        {"roomName":"Idle","difficulty":"EASY","humanPlayers":1,"botMode":"CONSERVATIVE",
                         "playerName":"Ann","tokenIndex":0}"""))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        JsonNode host = json.readTree(created);
        String roomId = host.get("roomId").asText();
        String me = host.get("playerId").asText();
        mvc.perform(post("/api/rooms/" + roomId + "/start").header("X-Player-Secret", host.get("secret").asText()))
                .andExpect(status().isOk());

        JsonNode game = room(roomId).get("game");
        assertEquals(me, game.get("currentPlayerId").asText());
        assertTrue(game.get("turnMsLeft").asLong() > 0);

        boolean away = false;
        long until = System.currentTimeMillis() + 15_000;
        while (System.currentTimeMillis() < until && !away) {
            Thread.sleep(200);
            game = room(roomId).get("game");
            for (JsonNode id : game.get("awayPlayerIds")) away |= id.asText().equals(me);
        }
        assertTrue(away, "player should be marked away after idle turns");
        assertTrue(game.get("turnNumber").asInt() > 1, "the game must keep moving");
        assertTrue(game.get("log").toString().contains("ran out of time"));
    }

    @Test
    void playerCanLeaveARunningGame() throws Exception {
        String created = mvc.perform(post("/api/rooms").contentType(MediaType.APPLICATION_JSON).content("""
                        {"roomName":"Leave","difficulty":"EASY","humanPlayers":1,"botMode":"AGGRESSIVE",
                         "playerName":"Ann","tokenIndex":0}"""))
                .andReturn().getResponse().getContentAsString();
        JsonNode host = json.readTree(created);
        String roomId = host.get("roomId").asText();
        String secret = host.get("secret").asText();
        mvc.perform(post("/api/rooms/" + roomId + "/start").header("X-Player-Secret", secret)).andExpect(status().isOk());
        mvc.perform(post("/api/rooms/" + roomId + "/actions").header("X-Player-Secret", secret)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"type\":\"RESIGN\"}"))
                .andExpect(status().isOk());

        JsonNode players = room(roomId).get("game").get("players");
        boolean annOut = false;
        for (JsonNode p : players) if (p.get("name").asText().equals("Ann")) annOut = p.get("bankrupt").asBoolean();
        assertTrue(annOut);
    }
}
