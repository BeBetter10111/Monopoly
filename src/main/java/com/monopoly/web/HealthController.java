package com.monopoly.web;

import com.monopoly.room.RoomService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** Used by Render's health check. */
@RestController
public class HealthController {

    private final RoomService rooms;

    public HealthController(RoomService rooms) {
        this.rooms = rooms;
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        return Map.of("status", "ok", "rooms", rooms.roomCount());
    }
}
