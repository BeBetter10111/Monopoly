package com.monopoly;

import com.monopoly.controller.ActionType;
import com.monopoly.controller.BotTurnHandler;
import com.monopoly.controller.GameCommand;
import com.monopoly.controller.GameConfig;
import com.monopoly.controller.GameController;
import com.monopoly.controller.GameRuleException;
import com.monopoly.controller.TurnPhase;
import com.monopoly.dice.Dice;
import com.monopoly.model.GameDifficulty;
import com.monopoly.model.player.AIPlayer;
import com.monopoly.model.player.HumanPlayer;
import com.monopoly.model.player.Player;
import com.monopoly.model.tile.OwnableTile;
import com.monopoly.model.trap.TrapType;
import com.monopoly.strategy.AggressiveBuyStrategy;
import com.monopoly.strategy.ConservativeBuyStrategy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class GameControllerTest {

    private FixedDice dice;
    private Player ann;
    private Player bob;
    private GameController game;

    @BeforeEach
    void setUp() {
        dice = new FixedDice();
        ann = new HumanPlayer("a", "Ann", 1500, 0);
        bob = new HumanPlayer("b", "Bob", 1500, 1);
        game = new GameController(GameConfig.forDifficulty(GameDifficulty.EASY), List.of(ann, bob), dice, new Random(1));
        game.start();
    }

    private void act(Player p, ActionType type) {
        game.handle(p.getId(), GameCommand.of(type));
    }

    /** Declines a purchase and lets everybody pass in the following auction. */
    static void declineAndPass(GameController g, String playerId) {
        g.handle(playerId, GameCommand.of(ActionType.DECLINE_BUY));
        if (g.getPhase() == TurnPhase.AUCTION) {
            for (String id : g.getAuction().getParticipants()) g.handle(id, GameCommand.bid(0));
        }
    }

    @Test
    void rollMovesAndOffersPurchase() {
        dice.queue(2, 4); // 6 → Bangkok
        act(ann, ActionType.ROLL);
        assertEquals(6, ann.getPosition());
        assertEquals(TurnPhase.AWAITING_DECISION, game.getPhase());

        act(ann, ActionType.BUY);
        assertEquals(ann, ((OwnableTile) game.getContext().getBoard().getTile(6)).getOwner());
        assertEquals(1400, ann.getBalance());
        assertEquals(TurnPhase.POST_ROLL, game.getPhase());

        act(ann, ActionType.END_TURN);
        assertEquals(bob, game.getCurrentPlayer());
        assertEquals(TurnPhase.WAITING_ROLL, game.getPhase());
    }

    @Test
    void otherPlayerCannotAct() {
        GameRuleException e = assertThrows(GameRuleException.class, () -> act(bob, ActionType.ROLL));
        assertTrue(e.getMessage().contains("not your turn"));
    }

    @Test
    void cannotEndTurnBeforeRolling() {
        assertThrows(GameRuleException.class, () -> act(ann, ActionType.END_TURN));
    }

    @Test
    void doublesGiveAnotherRoll() {
        dice.queue(1, 1).queue(1, 2); // 2 → Community Chest, then 3 → Phnom Penh
        act(ann, ActionType.ROLL);
        if (game.getPhase() == TurnPhase.AWAITING_DECISION) {
            // a card may have asked for a choice; skip through it
            fail("Unexpected decision from community chest in this deterministic setup: " + game.getPendingDecision());
        }
        assertTrue(game.canRollAgain());
        assertThrows(GameRuleException.class, () -> act(ann, ActionType.END_TURN));
    }

    @Test
    void threeDoublesSendToJail() {
        Player cat = new HumanPlayer("c", "Cat", 1500, 0);
        Player dan = new HumanPlayer("d", "Dan", 1500, 1);
        FixedDice d = new FixedDice().queue(3, 3).queue(4, 4).queue(5, 5);
        GameController g = new GameController(GameConfig.forDifficulty(GameDifficulty.EASY), List.of(cat, dan), d, new Random(2));
        g.start();
        for (int i = 0; i < 3; i++) {
            g.handle("c", GameCommand.of(ActionType.ROLL));
            if (g.getPhase() == TurnPhase.AWAITING_DECISION) declineAndPass(g, "c");
            if (cat.isInJail()) break;
        }
        assertTrue(cat.isInJail());
        assertFalse(g.canRollAgain());
    }

    @Test
    void payBailLeavesJail() {
        ann.goToJail();
        act(ann, ActionType.PAY_BAIL);
        assertFalse(ann.isInJail());
        assertEquals(1450, ann.getBalance());
    }

    @Test
    void failedJailRollsForceBailOnThirdTry() {
        ann.goToJail();
        dice.queue(1, 2);
        act(ann, ActionType.ROLL);
        assertTrue(ann.isInJail());
        act(ann, ActionType.END_TURN);
        // Bob's turn
        dice.queue(2, 3);
        act(bob, ActionType.ROLL);
        if (game.getPhase() == TurnPhase.AWAITING_DECISION) declineAndPass(game, "b");
        act(bob, ActionType.END_TURN);

        dice.queue(1, 2);
        act(ann, ActionType.ROLL);
        act(ann, ActionType.END_TURN);
        dice.queue(2, 3);
        act(bob, ActionType.ROLL);
        if (game.getPhase() == TurnPhase.AWAITING_DECISION) declineAndPass(game, "b");
        act(bob, ActionType.END_TURN);

        dice.queue(1, 3); // third failure → pays bail and moves 4 from jail (10 → 14)
        act(ann, ActionType.ROLL);
        assertFalse(ann.isInJail());
        assertEquals(14, ann.getPosition());
    }

    @Test
    void trapTriggersOnOpponent() {
        dice.queue(2, 4); // ann → 6
        act(ann, ActionType.ROLL);
        act(ann, ActionType.BUY);
        game.handle("a", GameCommand.placeTrap(6, TrapType.ICE));
        assertTrue(game.getContext().getBoard().getTile(6).hasTrap());
        act(ann, ActionType.END_TURN);

        dice.queue(1, 5); // bob → 6
        act(bob, ActionType.ROLL);
        assertTrue(bob.isFrozen());
        assertFalse(game.getContext().getBoard().getTile(6).hasTrap());
        int baseRent = 10; // Bangkok price 100 → base 10, ice trap doubles it in easy mode
        assertEquals(1500 - baseRent * 2, bob.getBalance());
    }

    @Test
    void declaringBankruptcyEndsTwoPlayerGame() {
        ann.charge(2000);
        act(ann, ActionType.DECLARE_BANKRUPTCY);
        assertTrue(ann.isBankrupt());
        assertEquals(TurnPhase.GAME_OVER, game.getPhase());
        assertEquals(bob, game.getWinner());
    }

    @Test
    void botOnlyGamesAlwaysFinish() {
        BotTurnHandler brain = new BotTurnHandler();
        for (int seed = 0; seed < 40; seed++) {
            Random rnd = new Random(seed);
            GameDifficulty diff = seed % 2 == 0 ? GameDifficulty.EASY : GameDifficulty.HARD;
            GameConfig cfg = GameConfig.forDifficulty(diff);
            List<Player> bots = List.of(
                    new AIPlayer("1", "B1", cfg.initialCapital(), 0, new AggressiveBuyStrategy()),
                    new AIPlayer("2", "B2", cfg.initialCapital(), 1, new ConservativeBuyStrategy()),
                    new AIPlayer("3", "B3", cfg.initialCapital(), 2, new AggressiveBuyStrategy()),
                    new AIPlayer("4", "B4", cfg.initialCapital(), 3, new ConservativeBuyStrategy()));
            GameController g = new GameController(cfg, bots, new Dice(rnd), rnd);
            g.start();

            int steps = 0;
            while (!g.isGameOver()) {
                BotTurnHandler.BotMove move = brain.nextBotMove(g).orElseThrow();
                g.handle(move.bot().getId(), move.command());
                assertTrue(++steps < 200_000, "game " + seed + " did not finish");
            }
            assertNotNull(g.getWinner(), "game " + seed + " has no winner");
            long moneyCheck = g.getPlayers().stream().filter(p -> !p.isBankrupt() && p.getBalance() < 0).count();
            assertTrue(moneyCheck <= 3);
        }
    }
}
