package com.monopoly.action;

import com.monopoly.context.GameContext;
import com.monopoly.interfaces.IAction;
import com.monopoly.model.player.Player;
import com.monopoly.model.tile.PropertyTile;
import com.monopoly.observer.GameEventType;

public class SellHouseAction implements IAction {
    private final PropertyTile tile;

    public SellHouseAction(PropertyTile tile) {
        this.tile = tile;
    }

    @Override
    public boolean execute(Player player, GameContext context) {
        if (tile.getOwner() != player) return false;
        if (!tile.sellHouse(context)) return false;
        context.log(GameEventType.HOUSE_SOLD, player,
                player.getName() + " sells a building on " + tile.getName() + " for $" + tile.getHouseCost() / 2 + ".");
        return true;
    }
}
