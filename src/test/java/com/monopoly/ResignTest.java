package com.monopoly;

import com.monopoly.controller.ActionType;
import com.monopoly.controller.GameCommand;
import com.monopoly.controller.GameConfig;
import com.monopoly.controller.GameController;
import com.monopoly.controller.GameRuleException;
import com.monopoly.controller.TurnPhase;
import com.monopoly.model.GameDifficulty;
import com.monopoly.model.player.HumanPlayer;
import com.monopoly.model.player.Player;
import com.monopoly.model.tile.OwnableTile;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class ResignTest {

    private FixedDice dice;
    private Player ann;
    private Player bob;
    private Player cat;
    private GameController game;

    @BeforeEach
    void setUp() {
        dice = new FixedDice();
        ann = new HumanPlayer("a", "Ann", 1500, 0);
        bob = new HumanPlayer("b", "Bob", 1500, 1);
        cat = new HumanPlayer("c", "Cat", 1500, 2);
        game = new GameController(GameConfig.forDifficulty(GameDifficulty.EASY), List.of(ann, bob, cat), dice, new Random(5));
        game.start();
    }

    private void resign(String id) {
        game.handle(id, GameCommand.of(ActionType.RESIGN));
    }

    @Test
    void currentPlayerLeavingPassesTheTurnAndFreesTiles() {
        OwnableTile vienna = (OwnableTile) game.getContext().getBoard().getTile(1);
        vienna.setOwner(ann);
        ann.addOwnedTile(vienna);

        resign("a");
        assertTrue(ann.isBankrupt());
        assertNull(vienna.getOwner());
        assertEquals(bob, game.getCurrentPlayer());
        assertEquals(TurnPhase.WAITING_ROLL, game.getPhase());
        assertThrows(GameRuleException.class, () -> game.handle("a", GameCommand.of(ActionType.ROLL)));
    }

    @Test
    void offTurnLeavingKeepsCurrentTurn() {
        resign("c");
        assertTrue(cat.isBankrupt());
        assertEquals(ann, game.getCurrentPlayer());
        dice.queue(1, 2);
        game.handle("a", GameCommand.of(ActionType.ROLL));
        GameControllerTest.declineAndPass(game, "a"); // auction only asks the two remaining players
        game.handle("a", GameCommand.of(ActionType.END_TURN));
        assertEquals(bob, game.getCurrentPlayer());
    }

    @Test
    void lastOpponentLeavingEndsTheGame() {
        resign("b");
        resign("c");
        assertEquals(TurnPhase.GAME_OVER, game.getPhase());
        assertEquals(ann, game.getWinner());
    }

    @Test
    void leavingDuringAnAuctionCountsAsPass() {
        dice.queue(2, 4);
        game.handle("a", GameCommand.of(ActionType.ROLL));
        game.handle("a", GameCommand.of(ActionType.DECLINE_BUY));
        game.handle("a", GameCommand.bid(40));
        game.handle("b", GameCommand.bid(30));
        resign("c");
        assertEquals(TurnPhase.POST_ROLL, game.getPhase());
        assertEquals(ann, ((OwnableTile) game.getContext().getBoard().getTile(6)).getOwner());
    }

    @Test
    void currentPlayerLeavingDuringAuctionMovesTurnOnAfterwards() {
        dice.queue(2, 4);
        game.handle("a", GameCommand.of(ActionType.ROLL));
        game.handle("a", GameCommand.of(ActionType.DECLINE_BUY));
        resign("a");
        assertEquals(TurnPhase.AUCTION, game.getPhase());
        game.handle("b", GameCommand.bid(50));
        game.handle("c", GameCommand.bid(0));
        assertEquals(bob, ((OwnableTile) game.getContext().getBoard().getTile(6)).getOwner());
        assertEquals(bob, game.getCurrentPlayer());
        assertEquals(TurnPhase.WAITING_ROLL, game.getPhase());
    }
}
