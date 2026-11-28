package com.monopoly.interfaces;

import com.monopoly.context.GameContext;
import com.monopoly.model.player.Player;

/**
 * Command pattern: one game action a player performs (buy, build, mortgage...).
 */
public interface IAction {
    /**
     * @return true if the action was performed, false if the rules did not allow it
     */
    boolean execute(Player player, GameContext context);
}
