package com.monopoly.action;

import com.monopoly.context.GameContext;
import com.monopoly.interfaces.IAction;
import com.monopoly.model.player.Player;
import com.monopoly.model.tile.OwnableTile;
import com.monopoly.observer.GameEventType;

public class MortgageAction implements IAction {
    private final OwnableTile tile;

    public MortgageAction(OwnableTile tile) {
        this.tile = tile;
    }

    @Override
    public boolean execute(Player player, GameContext context) {
        if (tile.getOwner() != player) return false;
        if (!tile.mortgage()) return false;
        context.log(GameEventType.MORTGAGED, player, player.getName() + " mortgages " + tile.getName()
                + " for $" + tile.getMortgageValue() + " (redeem within " + OwnableTile.MORTGAGE_TURN_LIMIT + " turns).");
        return true;
    }
}
