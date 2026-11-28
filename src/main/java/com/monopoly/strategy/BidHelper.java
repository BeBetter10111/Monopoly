package com.monopoly.strategy;

import com.monopoly.model.player.Player;
import com.monopoly.model.tile.OwnableTile;
import com.monopoly.model.tile.PropertyTile;
import com.monopoly.model.tile.RailroadTile;

/** Small shared helpers for the auction bids of both strategies. */
final class BidHelper {

    private BidHelper() {}

    static boolean buildsTowardsGroup(OwnableTile tile, Player player) {
        if (tile instanceof PropertyTile street) {
            return player.getProperties().stream().anyMatch(p -> p.getColorGroup().equals(street.getColorGroup()));
        }
        if (tile instanceof RailroadTile) {
            return player.countOwned(RailroadTile.class) > 0;
        }
        return false;
    }

    /** Rounds down to $5 and never bids more than {@code limit}. */
    static int cap(double wanted, int limit) {
        int bid = (int) Math.min(wanted, limit);
        return Math.max(0, bid / 5 * 5);
    }
}
