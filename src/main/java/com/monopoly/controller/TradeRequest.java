package com.monopoly.controller;

import java.util.List;

/**
 * What a player asks for when proposing a trade (the server assigns the id).
 */
public record TradeRequest(String toPlayerId, List<Integer> giveTiles, Integer giveCash,
                           List<Integer> getTiles, Integer getCash) {
}
