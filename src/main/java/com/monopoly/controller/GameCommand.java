package com.monopoly.controller;

import com.monopoly.model.trap.TrapType;

/**
 * One request from a player (human through the API, or a bot).
 *
 * @param tileIndex      for CHOOSE_TILE, BUILD_HOUSE, SELL_HOUSE, MORTGAGE, REDEEM, PLACE_TRAP
 * @param targetPlayerId for CHOOSE_PLAYER, USE_SWAP_CARD
 * @param forward        for CHOOSE_PLAYER with the "move" card
 * @param trapType       for PLACE_TRAP
 * @param amount         for BID
 * @param trade          for PROPOSE_TRADE
 */
public record GameCommand(ActionType type, Integer tileIndex, String targetPlayerId, Boolean forward,
                          TrapType trapType, Integer amount, TradeRequest trade) {

    public static GameCommand of(ActionType type) {
        return new GameCommand(type, null, null, null, null, null, null);
    }

    public static GameCommand onTile(ActionType type, int tileIndex) {
        return new GameCommand(type, tileIndex, null, null, null, null, null);
    }

    public static GameCommand choosePlayer(String targetPlayerId, boolean forward) {
        return new GameCommand(ActionType.CHOOSE_PLAYER, null, targetPlayerId, forward, null, null, null);
    }

    public static GameCommand swapCard(String targetPlayerId) {
        return new GameCommand(ActionType.USE_SWAP_CARD, null, targetPlayerId, null, null, null, null);
    }

    public static GameCommand placeTrap(int tileIndex, TrapType trapType) {
        return new GameCommand(ActionType.PLACE_TRAP, tileIndex, null, null, trapType, null, null);
    }

    public static GameCommand bid(int amount) {
        return new GameCommand(ActionType.BID, null, null, null, null, amount, null);
    }

    public static GameCommand proposeTrade(TradeRequest trade) {
        return new GameCommand(ActionType.PROPOSE_TRADE, null, null, null, null, null, trade);
    }
}
