package com.monopoly.observer;

/**
 * Immutable record of something that happened in the game.
 *
 * @param seq      increasing sequence number inside one game
 * @param type     what kind of event it is
 * @param playerId id of the player the event is about (may be null)
 * @param message  human readable text shown in the game log
 */
public record GameEvent(long seq, GameEventType type, String playerId, String message) {
}
