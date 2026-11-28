package com.monopoly.action;

import com.monopoly.context.GameContext;
import com.monopoly.interfaces.IAction;
import com.monopoly.model.player.Player;
import com.monopoly.model.tile.PropertyTile;
import com.monopoly.observer.GameEventType;

public class BuildHouseAction implements IAction {
    private final PropertyTile tile;

    public BuildHouseAction(PropertyTile tile) {
        this.tile = tile;
    }

    @Override
    public boolean execute(Player player, GameContext context) {
        if (tile.getOwner() != player) return false;
        if (!tile.buildHouse(context)) return false;
        String what = tile.hasHotel() ? "a hotel" : "house #" + tile.getHouses();
        context.log(GameEventType.HOUSE_BUILT, player,
                player.getName() + " builds " + what + " on " + tile.getName() + " for $" + tile.getHouseCost() + ".");
        return true;
    }
}
