package com.monopoly.interfaces;

import com.monopoly.model.player.Player;
import com.monopoly.model.tile.OwnableTile;
import com.monopoly.model.tile.PropertyTile;

/**
 * Strategy pattern: how a bot decides to spend money.
 */
public interface IBuyStrategy {
    boolean shouldBuy(OwnableTile tile, Player player);
    boolean shouldBuildHouse(PropertyTile tile, Player player);
    String getName();
}
