package com.monopoly.model.tile;

import com.monopoly.context.GameContext;
import com.monopoly.model.player.Player;

public class JailTile extends Tile {

    public static final int JAIL_POSITION = Player.JAIL_POSITION;

    public JailTile(int position) {
        super(position, "Jail / Just Visiting");
    }

    @Override
    public void onLand(Player player, GameContext context) {
        // Đi ngang qua hoặc đứng lại chỉ là "Just Visiting" — không làm gì
    }

    public static void sendToJail(Player player) {
        player.goToJail();
    }
}
