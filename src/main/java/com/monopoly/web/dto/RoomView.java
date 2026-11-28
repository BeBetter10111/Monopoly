package com.monopoly.web.dto;

import java.util.List;

public record RoomView(String id, String name, String difficulty, String status, int humanSeats,
                       String botMode, int initialCapital, String hostPlayerId, long version,
                       List<SeatView> seats, GameView game) {

    public record SeatView(String playerId, String name, int tokenIndex, boolean bot, boolean host) {
    }
}
