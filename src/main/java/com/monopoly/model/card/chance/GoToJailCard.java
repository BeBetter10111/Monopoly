package com.monopoly.model.card.chance;

import com.monopoly.context.GameContext;
import com.monopoly.model.card.ChanceCard;
import com.monopoly.model.player.Player;

public class GoToJailCard extends ChanceCard {
    public GoToJailCard(String description) {
        super(description);
    }

    @Override
    public void apply(Player player, GameContext context) {
        context.sendToJail(player);
    }
}
