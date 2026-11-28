package com.monopoly.model.card.community;

import com.monopoly.context.GameContext;
import com.monopoly.model.card.CommunityChestCard;
import com.monopoly.model.player.Player;

public class PayToPlayersCard extends CommunityChestCard {
    private final int amount;

    public PayToPlayersCard(String description, int amount) {
        super(description);
        this.amount = amount;
    }

    @Override
    public void apply(Player player, GameContext context) {
        for (Player other : context.getOtherPlayers(player)) {
            context.transfer(player, other, amount, "card payment");
        }
    }
}
