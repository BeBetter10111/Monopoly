package com.monopoly.room;

/**
 * One seat in a room. {@code secret} is only ever returned to the person who took the seat;
 * it proves who is sending an action. {@code playerId} is public.
 *
 * @param userId the account that took the seat, or null for guests and bots
 */
public record RoomSeat(String playerId, String secret, String name, int tokenIndex, boolean bot, Long userId) {
}
