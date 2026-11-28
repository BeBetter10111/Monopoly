package com.monopoly.controller;

import java.util.List;

/**
 * A trade proposal: {@code fromId} gives {@code giveTiles} + {@code giveCash}
 * and receives {@code getTiles} + {@code getCash} from {@code toId}.
 */
public record TradeOffer(long id, String fromId, String toId,
                         List<Integer> giveTiles, int giveCash,
                         List<Integer> getTiles, int getCash) {

    public TradeOffer {
        giveTiles = giveTiles == null ? List.of() : List.copyOf(giveTiles);
        getTiles = getTiles == null ? List.of() : List.copyOf(getTiles);
    }
}
