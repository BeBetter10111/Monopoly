package com.monopoly.controller;

import com.monopoly.model.card.chance.TargetPlayerCard;

/**
 * A choice the current player has to make before the turn can continue.
 *
 * @param tileIndex the tile on offer (BUY only)
 * @param price     price of the tile on offer (BUY only)
 * @param card      the card waiting for a target (TARGET_PLAYER only)
 */
public record PendingDecision(Type type, String playerId, Integer tileIndex, int price,
                              String message, TargetPlayerCard card) {

    public enum Type { BUY, AIRPLANE, TARGET_PLAYER }

    public static PendingDecision buy(String playerId, int tileIndex, int price, String message) {
        return new PendingDecision(Type.BUY, playerId, tileIndex, price, message, null);
    }

    public static PendingDecision airplane(String playerId, String message) {
        return new PendingDecision(Type.AIRPLANE, playerId, null, 0, message, null);
    }

    public static PendingDecision target(String playerId, TargetPlayerCard card) {
        return new PendingDecision(Type.TARGET_PLAYER, playerId, null, 0, card.getDescription(), card);
    }
}
