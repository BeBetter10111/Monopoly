package com.monopoly.model.tile;

import com.monopoly.context.GameContext;
import com.monopoly.model.player.Player;

/**
 * Electric Co. / Water Works. Rent = dice total x4 (one utility) or x10 (both).
 */
public class UtilityTile extends OwnableTile {

    public static final int PRICE = 150;
    private static final int SINGLE_MULTIPLIER = 4;
    private static final int BOTH_MULTIPLIER = 10;

    public UtilityTile(int position, String name) {
        super(position, name, PRICE);
    }

    @Override
    public int calcRent(Player lander, GameContext context) {
        Player owner = getOwner();
        if (owner == null) return 0;
        long count = owner.countOwned(UtilityTile.class);
        int multiplier = count >= 2 ? BOTH_MULTIPLIER : SINGLE_MULTIPLIER;
        return context.getBank().getLastDiceTotal() * multiplier;
    }
}
