package com.monopoly.model.card.chance;

import com.monopoly.context.GameContext;
import com.monopoly.model.card.ChanceCard;
import com.monopoly.model.player.Player;

public class MoneyCard extends ChanceCard {
    private final int amount;

    public MoneyCard(String description, int amount) {
        super(description);
        this.amount = amount;
    }

    @Override
    public void apply(Player player, GameContext context) {
        if (amount >= 0) {
            context.payFromBank(player, amount);
        } else {
            context.payToBank(player, -amount, getDescription());
        }
    }

    public int getAmount() {
        return amount;
    }
}
