package com.monopoly;

import com.monopoly.controller.ActionType;
import com.monopoly.controller.BotTurnHandler;
import com.monopoly.controller.GameCommand;
import com.monopoly.controller.GameConfig;
import com.monopoly.controller.GameController;
import com.monopoly.controller.GameRuleException;
import com.monopoly.controller.PendingDecision;
import com.monopoly.controller.TurnPhase;
import com.monopoly.model.GameDifficulty;
import com.monopoly.model.card.chance.TargetPlayerCard.Effect;
import com.monopoly.model.player.AIPlayer;
import com.monopoly.model.player.HumanPlayer;
import com.monopoly.model.player.Player;
import com.monopoly.model.tile.OwnableTile;
import com.monopoly.model.tile.Tile;
import com.monopoly.model.trap.SwapTrap;
import com.monopoly.strategy.AggressiveBuyStrategy;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Chance "target a player" cards and traps in tricky situations (players in jail, nobody with buildings...).
 * The first player rolls 3 + 4 onto Chance; we search the card-shuffle seed that draws the wanted card,
 * so every test goes through the real game flow.
 */
class CardLogicTest {

    private Player ann;
    private Player bob;
    private Player cat;
    private GameController game;

    /** Starts a game where Ann draws a target card with {@code effect} from Chance on her first roll. */
    private void annDraws(Effect effect, boolean annIsBot, Consumer<GameController> before) {
        for (int seed = 0; seed < 5000; seed++) {
            ann = annIsBot ? new AIPlayer("a", "Ann", 1500, 0, new AggressiveBuyStrategy()) : new HumanPlayer("a", "Ann", 1500, 0);
            bob = new HumanPlayer("b", "Bob", 1500, 1);
            cat = new HumanPlayer("c", "Cat", 1500, 2);
            game = new GameController(GameConfig.forDifficulty(GameDifficulty.EASY), List.of(ann, bob, cat),
                    new FixedDice().queue(3, 4), new Random(seed));
            game.start();
            before.accept(game);
            game.handle("a", GameCommand.of(ActionType.ROLL));
            String lastCard = game.getContext().getActionHistory().getActions().stream()
                    .filter(m -> m.startsWith("Chance")).reduce((x, y) -> y).orElse("");
            if (lastCard.toLowerCase().contains(keyword(effect))) return;
        }
        fail("no seed draws " + effect);
    }

    private static String keyword(Effect effect) {
        return switch (effect) {
            case SEND_TO_JAIL -> "send to jail";
            case MOVE -> "move 3 spaces";
            case FREEZE -> "freeze";
            case DOWNGRADE_HOUSE -> "downgrade";
            case SWAP -> "swap places";
        };
    }

    @Test
    void freezeCardSkipsTheTargetsNextTurn() {
        annDraws(Effect.FREEZE, false, g -> {});
        assertEquals(TurnPhase.AWAITING_DECISION, game.getPhase());
        assertEquals(PendingDecision.Type.TARGET_PLAYER, game.getPendingDecision().type());

        game.handle("a", GameCommand.choosePlayer("b", true));
        assertEquals(1, bob.getFrozenTurns());
        game.handle("a", GameCommand.of(ActionType.END_TURN));

        assertEquals(cat, game.getCurrentPlayer(), "Bob is frozen, so Cat plays next");
        assertEquals(0, bob.getFrozenTurns());
    }

    @Test
    void jailedPlayersCannotBeMovedOrSwapped() {
        for (Effect effect : List.of(Effect.MOVE, Effect.SWAP, Effect.SEND_TO_JAIL)) {
            annDraws(effect, false, g -> bob.goToJail());
            assertEquals(PendingDecision.Type.TARGET_PLAYER, game.getPendingDecision().type(), effect.name());
            assertFalse(game.getPendingDecision().card().validTargets(ann, game.getContext()).contains(bob), effect.name());

            assertThrows(GameRuleException.class, () -> game.handle("a", GameCommand.choosePlayer("b", true)), effect.name());
            assertTrue(bob.isInJail());
            assertEquals(10, bob.getPosition());

            game.handle("a", GameCommand.choosePlayer("c", true)); // Cat is a valid target
            assertNull(game.getPendingDecision());
        }
    }

    @Test
    void downgradeCardWithoutBuildingsHasNoEffect() {
        annDraws(Effect.DOWNGRADE_HOUSE, false, g -> {});
        assertNull(game.getPendingDecision(), "no pointless choice");
        assertNotEquals(TurnPhase.AWAITING_DECISION, game.getPhase());
        assertTrue(game.getContext().getActionHistory().getActions().stream().anyMatch(m -> m.contains("no effect")));
    }

    @Test
    void downgradeOnlyTargetsPlayersWithBuildings() {
        annDraws(Effect.DOWNGRADE_HOUSE, false, g -> {
            for (int i : new int[]{37, 39}) {
                OwnableTile t = (OwnableTile) g.getContext().getBoard().getTile(i);
                t.setOwner(cat);
                cat.addOwnedTile(t);
            }
            assertTrue(((com.monopoly.model.tile.PropertyTile) g.getContext().getBoard().getTile(37)).buildHouse(g.getContext()));
        });
        List<Player> targets = game.getPendingDecision().card().validTargets(ann, game.getContext());
        assertEquals(List.of(cat), targets);
        game.handle("a", GameCommand.choosePlayer("c", true));
        assertEquals(0, ((com.monopoly.model.tile.PropertyTile) game.getContext().getBoard().getTile(37)).getHouses());
    }

    @Test
    void botPicksOnlyValidTargets() {
        annDraws(Effect.MOVE, true, g -> {
            bob.goToJail();
            bob.receive(5000); // richest, but in jail
        });
        GameCommand command = new BotTurnHandler().nextBotMove(game).orElseThrow().command();
        assertEquals(ActionType.CHOOSE_PLAYER, command.type());
        assertEquals("c", command.targetPlayerId());
        game.handle("a", command);
    }

    @Test
    void iceTrapCancelsTheExtraRollFromDoubles() {
        Player owner = new HumanPlayer("a", "Ann", 1500, 0);
        Player victim = new HumanPlayer("b", "Bob", 1500, 1);
        GameController g = new GameController(GameConfig.forDifficulty(GameDifficulty.EASY), List.of(victim, owner),
                new FixedDice().queue(3, 3), new Random(1));
        g.start();
        Tile bangkok = g.getContext().getBoard().getTile(6);
        ((OwnableTile) bangkok).setOwner(owner);
        owner.addOwnedTile((OwnableTile) bangkok);
        bangkok.placeTrap(new com.monopoly.model.trap.IceTrap(owner, 6));

        g.handle("b", GameCommand.of(ActionType.ROLL)); // doubles onto the ice trap
        assertTrue(victim.isFrozen());
        assertFalse(g.canRollAgain());
        g.handle("b", GameCommand.of(ActionType.END_TURN));
    }

    @Test
    void swapTrapWaitsWhileItsOwnerIsInJail() {
        Player owner = new HumanPlayer("a", "Ann", 1500, 0);
        Player victim = new HumanPlayer("b", "Bob", 1500, 1);
        GameController g = new GameController(GameConfig.forDifficulty(GameDifficulty.EASY), List.of(owner, victim),
                new FixedDice().queue(1, 2).queue(2, 4), new Random(1));
        g.start();
        Tile bangkok = g.getContext().getBoard().getTile(6);
        ((OwnableTile) bangkok).setOwner(owner);
        owner.addOwnedTile((OwnableTile) bangkok);
        bangkok.placeTrap(new SwapTrap(owner, 6));

        // Ann rolls 3 → Phnom Penh, then goes to jail; Bob then lands on the trap.
        g.handle("a", GameCommand.of(ActionType.ROLL));
        GameControllerTest.declineAndPass(g, "a");
        owner.goToJail();
        g.handle("a", GameCommand.of(ActionType.END_TURN));
        g.handle("b", GameCommand.of(ActionType.ROLL));

        assertTrue(owner.isInJail());
        assertEquals(10, owner.getPosition(), "the jailed owner stays in jail");
        assertEquals(6, victim.getPosition());
        assertTrue(bangkok.hasTrap(), "the trap waits for a later victim");
    }
}
