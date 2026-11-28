package com.monopoly.action;

import com.monopoly.context.GameContext;
import com.monopoly.interfaces.IAction;
import com.monopoly.model.player.Player;
import com.monopoly.model.tile.OwnableTile;
import com.monopoly.observer.GameEventType;

public class BuyPropertyAction implements IAction {
    private final OwnableTile tile;

    public BuyPropertyAction(OwnableTile tile) {
        this.tile = tile;
    }

    @Override
    public boolean execute(Player player, GameContext context) {
        if (tile.isOwned()) return false;
        if (!player.spend(tile.getPrice())) return false;
        tile.setOwner(player);
        player.addOwnedTile(tile);
        context.getBank().collect(player, tile.getPrice(), "bought " + tile.getName());
        context.log(GameEventType.PROPERTY_BOUGHT, player,
                player.getName() + " buys " + tile.getName() + " for $" + tile.getPrice() + ".");
        return true;
    }
}
