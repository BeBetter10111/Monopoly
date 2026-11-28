package com.monopoly.model.card.chance;

import com.monopoly.context.GameContext;
import com.monopoly.model.card.ChanceCard;
import com.monopoly.model.player.Player;

/**
 * absolute = true  → đi thẳng tới ô {@code value} (luôn đi tiến, qua GO thì nhận $200)
 * absolute = false → đi {@code value} bước (âm = đi lùi)
 * After moving, the player resolves the tile they land on.
 */
public class MoveCard extends ChanceCard {
    private final int value;
    private final boolean absolute;

    public MoveCard(String description, int value, boolean absolute) {
        super(description);
        this.value = value;
        this.absolute = absolute;
    }

    @Override
    public void apply(Player player, GameContext context) {
        boolean passedGo = absolute ? player.advanceTo(value) : player.move(value);
        if (passedGo) {
            context.notifyPassedGo(player);
        }
        context.landOn(player);
    }
}
