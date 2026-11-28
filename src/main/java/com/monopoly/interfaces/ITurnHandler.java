package com.monopoly.interfaces;

import com.monopoly.controller.GameCommand;
import com.monopoly.controller.GameController;
import com.monopoly.model.player.Player;

/**
 * Decides the next command for a player whose turn it is.
 * Implemented by the bot "brain" so bots go through exactly the same rules as humans.
 */
public interface ITurnHandler {
    GameCommand nextCommand(GameController game, Player player);
}
