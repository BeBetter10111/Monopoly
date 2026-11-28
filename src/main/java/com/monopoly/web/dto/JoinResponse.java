package com.monopoly.web.dto;

/**
 * Returned only to the person who created / joined. Keep {@code secret} private:
 * it must be sent in the X-Player-Secret header with every action.
 */
public record JoinResponse(String roomId, String playerId, String secret, RoomView room) {
}
