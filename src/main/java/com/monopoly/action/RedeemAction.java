package com.monopoly.action;

import com.monopoly.context.GameContext;
import com.monopoly.interfaces.IAction;
import com.monopoly.model.player.Player;
import com.monopoly.model.tile.OwnableTile;
import com.monopoly.observer.GameEventType;

public class RedeemAction implements IAction {
    private final OwnableTile tile;

    public RedeemAction(OwnableTile tile) {
        this.tile = tile;
    }

    @Override
    public boolean execute(Player player, GameContext context) {
        if (tile.getOwner() != player) return false;
        if (!tile.redeem()) return false;
        context.log(GameEventType.REDEEMED, player,
                player.getName() + " redeems " + tile.getName() + " for $" + tile.getRedeemCost() + ".");
        return true;
    }
}
