package com.monopoly.model.tile;

import com.monopoly.context.GameContext;
import com.monopoly.model.player.Player;

public class TaxTile extends Tile {

    private final int taxAmount;

    public TaxTile(int position, String name, int taxAmount) {
        super(position, name);
        this.taxAmount = taxAmount;
    }

    @Override
    public void onLand(Player player, GameContext context) {
        context.payToBank(player, taxAmount, name);
    }

    public int getTaxAmount() {
        return taxAmount;
    }
}
