package com.monopoly.model.tile;

import com.monopoly.context.GameContext;
import com.monopoly.model.player.Player;

/**
 * GO. The $200 bonus is paid by {@link Player#move(int)} when passing or landing,
 * so landing here does nothing extra (otherwise the player would be paid twice).
 */
public class GoTile extends Tile {

    public GoTile(int position) {
        super(position, "GO");
    }

    @Override
    public void onLand(Player player, GameContext context) {
        // bonus already paid while moving
    }

    public int getReward() {
        return Player.GO_BONUS;
    }
}
