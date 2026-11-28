package com.monopoly.web.dto;

import java.util.List;

/**
 * Full public snapshot of a running game. Sent to everybody after every change,
 * so the frontend never has to merge partial updates.
 */
public record GameView(String phase,
                       String currentPlayerId,
                       boolean canRollAgain,
                       int[] lastRoll,
                       int turnNumber,
                       String winnerId,
                       PendingView pending,
                       AuctionView auction,
                       TradeView trade,
                       Long turnMsLeft,
                       List<String> awayPlayerIds,
                       List<PlayerView> players,
                       List<TileView> tiles,
                       List<EventView> log,
                       RulesView rules) {

    public record PlayerView(String id, String name, int tokenIndex, int colorIndex, boolean bot,
                             int balance, int netWorth, int position, boolean inJail, int jailTurns,
                             int frozenTurns, int jailFreeCards, int swapCards, boolean bankrupt,
                             int debtTurnsRemaining) {
    }

    public record TileView(int index, String name, String type, Integer price, String colorGroup,
                           String ownerId, int houses, boolean mortgaged, int mortgageTurnsLeft,
                           Integer currentRent, int[] rentTiers, Integer houseCost, Integer taxAmount,
                           Integer mortgageValue, Integer redeemCost, TrapView trap) {
    }

    public record TrapView(String type, String ownerId) {
    }

    /** @param targetIds players this card may be used on (TARGET_PLAYER only) */
    public record PendingView(String type, String playerId, Integer tileIndex, int price, String message,
                              String cardEffect, List<String> targetIds) {
    }

    /** Bids stay secret until the auction closes: only who has already bid is shown. */
    public record AuctionView(long id, int tileIndex, List<String> participantIds, List<String> biddersDone,
                              long msLeft) {
    }

    public record TradeView(long id, String fromId, String toId, List<Integer> giveTiles, int giveCash,
                            List<Integer> getTiles, int getCash) {
    }

    public record EventView(long seq, String type, String playerId, String message) {
    }

    public record RulesView(String difficulty, int bailAmount, int maxJailTurns, int trapCost,
                            int debtGraceTurns, int maxTurns, int mortgageTurnLimit) {
    }
}
