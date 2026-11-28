package com.monopoly.interfaces;

import com.monopoly.context.GameContext;
import com.monopoly.model.player.Player;

/**
 * A Chance / Community Chest card. Cards that need a player's choice
 * (airplane, target player) ask the {@link GameContext} to open a pending decision.
 */
public interface ICard {
    void apply(Player player, GameContext context);
    String getDescription();
}
