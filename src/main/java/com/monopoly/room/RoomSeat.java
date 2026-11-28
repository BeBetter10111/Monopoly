package com.monopoly.room;

/**
 * One seat in a room. {@code secret} is only ever returned to the person who took the seat;
 * it proves who is sending an action. {@code playerId} is public.
 */
public record RoomSeat(String playerId, String secret, String name, int tokenIndex, boolean bot) {
}
