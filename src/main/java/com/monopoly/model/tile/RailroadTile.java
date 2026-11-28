package com.monopoly.model.tile;

import com.monopoly.context.GameContext;
import com.monopoly.model.player.Player;

/**
 * A station. Rent doubles for every extra station the owner has: 25, 50, 100, 200.
 */
public class RailroadTile extends OwnableTile {

    public static final int PRICE = 200;
    private static final int BASE_RENT = 25;

    public RailroadTile(int position, String name) {
        super(position, name, PRICE);
    }

    @Override
    public int calcRent(Player lander, GameContext context) {
        Player owner = getOwner();
        if (owner == null) return 0;
        long count = Math.max(1, owner.countOwned(RailroadTile.class));
        return BASE_RENT * (1 << (count - 1));
    }
}
