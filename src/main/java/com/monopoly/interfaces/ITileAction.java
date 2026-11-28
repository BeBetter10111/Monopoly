package com.monopoly.interfaces;

import com.monopoly.context.GameContext;
import com.monopoly.model.player.Player;

/**
 * Behaviour that runs when a player lands on a tile.
 */
public interface ITileAction {
    void onLand(Player player, GameContext context);
}
