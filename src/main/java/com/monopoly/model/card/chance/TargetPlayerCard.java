package com.monopoly.model.card.chance;

import com.monopoly.context.GameContext;
import com.monopoly.model.GameDifficulty;
import com.monopoly.model.card.ChanceCard;
import com.monopoly.model.player.Player;
import com.monopoly.model.tile.PropertyTile;
import com.monopoly.observer.GameEventType;

import java.util.Comparator;
import java.util.List;

/**
 * Custom rule: the player who draws this card picks another player as the target.
 * Drawing it opens a pending decision; the game calls {@link #applyTo} once a target is chosen.
 */
public class TargetPlayerCard extends ChanceCard {

    public enum Effect { SEND_TO_JAIL, MOVE, FREEZE, DOWNGRADE_HOUSE, SWAP }

    public static final int MOVE_STEPS = 3;

    private final Effect effect;

    public TargetPlayerCard(String description, Effect effect) {
        super(description);
        this.effect = effect;
    }

    @Override
    public void apply(Player player, GameContext context) {
        if (effect == Effect.SWAP && context.getDifficulty() == GameDifficulty.HARD) {
            // Hard mode: giữ lại thẻ swap để dùng khi bị vào tù
            player.addHardModeSwapCard();
            context.log(GameEventType.INFO, player, player.getName() + " keeps a Swap card for later.");
            return;
        }
        if (validTargets(player, context).isEmpty()) {
            context.log(GameEventType.INFO, player, "Nobody can be targeted by this card right now - it has no effect.");
            return;
        }
        context.triggerTargetPlayerChoice(player, this);
    }

    /**
     * Whether {@code target} makes sense for this card. Players in jail cannot be moved, swapped or jailed again,
     * and "downgrade" needs someone with buildings.
     */
    public boolean isValidTarget(Player player, Player target) {
        if (target == null || target == player || target.isBankrupt()) return false;
        return switch (effect) {
            case SEND_TO_JAIL, MOVE, SWAP -> !target.isInJail();
            case FREEZE -> true;
            case DOWNGRADE_HOUSE -> target.getProperties().stream().anyMatch(p -> p.getHouses() > 0);
        };
    }

    public List<Player> validTargets(Player player, GameContext context) {
        return context.getOtherPlayers(player).stream().filter(t -> isValidTarget(player, t)).toList();
    }

    /**
     * @param forward only used by {@link Effect#MOVE}
     */
    public void applyTo(Player player, Player target, boolean forward, GameContext context) {
        switch (effect) {
            case SEND_TO_JAIL -> context.sendToJail(target);
            case MOVE -> {
                boolean passedGo = target.move(forward ? MOVE_STEPS : -MOVE_STEPS);
                if (passedGo) context.notifyPassedGo(target);
                context.log(GameEventType.MOVED, target, target.getName() + " was moved "
                        + (forward ? "forward" : "back") + " " + MOVE_STEPS + " spaces.");
            }
            case FREEZE -> {
                target.setFrozenTurns(target.getFrozenTurns() + 1);
                context.log(GameEventType.INFO, target, target.getName() + " is frozen for 1 turn.");
            }
            case DOWNGRADE_HOUSE -> {
                PropertyTile best = target.getProperties().stream()
                        .filter(p -> p.getHouses() > 0)
                        .max(Comparator.comparingInt(PropertyTile::getHouses))
                        .orElse(null);
                if (best != null && best.downgrade()) {
                    context.log(GameEventType.HOUSE_SOLD, target, best.getName() + " lost one building level.");
                } else {
                    context.log(GameEventType.INFO, target, target.getName() + " has no buildings to downgrade.");
                }
            }
            case SWAP -> {
                int a = player.getPosition();
                player.setPosition(target.getPosition());
                target.setPosition(a);
                context.log(GameEventType.MOVED, target, player.getName() + " swapped places with " + target.getName() + ".");
            }
        }
    }

    public Effect getEffect() {
        return effect;
    }
}
