package com.monopoly.model.tile;

import com.monopoly.context.GameContext;
import com.monopoly.model.player.Player;

/**
 * Free resting corner (shown as the "Airport" corner on this board).
 */
public class FreeParkingTile extends Tile {

    public FreeParkingTile(int position, String name) {
        super(position, name);
    }

    public FreeParkingTile(int position) {
        this(position, "Free Parking");
    }

    @Override
    public void onLand(Player player, GameContext context) {
        // Không có hiệu ứng theo luật chuẩn
    }
}
