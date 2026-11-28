package com.monopoly.room;

/**
 * One chat line in a room.
 *
 * @param at server time in epoch milliseconds
 */
public record ChatMessage(long seq, String playerId, String name, String text, long at) {
}
