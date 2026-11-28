package com.monopoly.model.card.chance;

import com.monopoly.context.GameContext;
import com.monopoly.model.card.ChanceCard;
import com.monopoly.model.player.Player;

public class JailFreeCard extends ChanceCard {
    public JailFreeCard(String description) {
        super(description);
    }

    @Override
    public void apply(Player player, GameContext context) {
        player.addJailFreeCard();
    }
}
