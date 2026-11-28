package com.monopoly.strategy;

import com.monopoly.interfaces.IBuyStrategy;
import com.monopoly.model.player.Player;
import com.monopoly.model.tile.OwnableTile;
import com.monopoly.model.tile.PropertyTile;

/**
 * Aggressive bot: buys almost everything and builds as soon as it has a monopoly,
 * keeping only a small cash reserve.
 */
public class AggressiveBuyStrategy implements IBuyStrategy {

    private static final int MIN_BALANCE_AFTER_BUY = 100;
    private static final int MIN_BALANCE_AFTER_BUILD = 150;

    @Override
    public boolean shouldBuy(OwnableTile tile, Player player) {
        int balanceAfterBuy = player.getBalance() - tile.getPrice();
        return balanceAfterBuy >= MIN_BALANCE_AFTER_BUY;
    }

    @Override
    public boolean shouldBuildHouse(PropertyTile tile, Player player) {
        if (!tile.canBuildHouse()) return false;
        return player.getBalance() - tile.getHouseCost() >= MIN_BALANCE_AFTER_BUILD;
    }

    /** Bids up to 90% of the price (110% if it adds to a colour group it already has). */
    @Override
    public int maxAuctionBid(OwnableTile tile, Player player) {
        double factor = BidHelper.buildsTowardsGroup(tile, player) ? 1.1 : 0.9;
        return BidHelper.cap(tile.getPrice() * factor, player.getBalance() - MIN_BALANCE_AFTER_BUY);
    }

    @Override
    public String getName() {
        return "Aggressive";
    }
}
