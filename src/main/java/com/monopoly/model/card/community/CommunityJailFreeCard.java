package com.monopoly.model.card.community;

import com.monopoly.context.GameContext;
import com.monopoly.model.card.CommunityChestCard;
import com.monopoly.model.player.Player;

public class CommunityJailFreeCard extends CommunityChestCard {
    public CommunityJailFreeCard(String description) {
        super(description);
    }

    @Override
    public void apply(Player player, GameContext context) {
        player.addJailFreeCard();
    }
}
