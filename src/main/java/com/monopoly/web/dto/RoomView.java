package com.monopoly.web.dto;

import java.util.List;

public record RoomView(String id, String name, String difficulty, String status, int humanSeats,
                       String botMode, int initialCapital, String hostPlayerId, long version,
                       List<SeatView> seats, GameView game, List<ChatView> chat) {

    public record ChatView(long seq, String playerId, String name, String text, long at) {
    }


    /** @param registered the seat belongs to a logged-in account */
    public record SeatView(String playerId, String name, int tokenIndex, boolean bot, boolean host, boolean registered) {
    }
}
