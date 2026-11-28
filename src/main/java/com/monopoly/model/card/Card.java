package com.monopoly.model.card;

import com.monopoly.context.GameContext;
import com.monopoly.interfaces.ICard;
import com.monopoly.model.player.Player;

public abstract class Card implements ICard {
    protected final String description;

    protected Card(String description) {
        this.description = description;
    }

    @Override
    public String getDescription() {
        return description;
    }

    @Override
    public abstract void apply(Player player, GameContext context);
}
