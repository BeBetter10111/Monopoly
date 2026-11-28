package com.monopoly.controller;

import com.monopoly.context.GameContext;
import com.monopoly.model.player.Player;
import com.monopoly.observer.GameEventType;

/**
 * Hard mode only: a jailed player can spend a Swap card to trade places with another player,
 * who goes to jail instead.
 */
public class HardModeService {
    public boolean tryUseSwapCardFromJail(Player jailedPlayer, Player target, GameContext context) {
        if (jailedPlayer == null || target == null || jailedPlayer == target) return false;
        if (!jailedPlayer.isInJail() || target.isInJail() || target.isBankrupt()) return false;
        if (!jailedPlayer.useHardModeSwapCard()) return false;

        int targetPos = target.getPosition();
        jailedPlayer.setInJail(false);
        jailedPlayer.setPosition(targetPos);
        target.goToJail();

        context.log(GameEventType.JAILED, target,
                jailedPlayer.getName() + " used a Swap card: " + target.getName() + " goes to jail instead!");
        return true;
    }
}
