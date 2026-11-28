package com.monopoly;

import com.monopoly.context.GameContext;
import com.monopoly.controller.GameConfig;
import com.monopoly.controller.PendingDecision;
import com.monopoly.model.GameDifficulty;
import com.monopoly.model.board.Board;
import com.monopoly.model.board.BoardFactory;
import com.monopoly.model.card.CardFactory;
import com.monopoly.model.finance.Bank;
import com.monopoly.model.player.HumanPlayer;
import com.monopoly.model.player.Player;
import com.monopoly.model.tile.OwnableTile;
import com.monopoly.model.tile.PropertyTile;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TileActionTest {

    private Board board;
    private GameContext ctx;
    private Player ann;
    private Player bob;

    @BeforeEach
    void setUp() {
        board = BoardFactory.createStandardBoard(CardFactory.createChanceDeck(), CardFactory.createCommunityChestDeck());
        ann = new HumanPlayer("a", "Ann", 1500, 0);
        bob = new HumanPlayer("b", "Bob", 1500, 1);
        ctx = new GameContext(board, new Bank(), List.of(ann, bob), GameConfig.forDifficulty(GameDifficulty.EASY));
    }

    private void give(Player p, int index) {
        OwnableTile t = (OwnableTile) board.getTile(index);
        t.setOwner(p);
        p.addOwnedTile(t);
    }

    private void landOn(Player p, int index) {
        p.setPosition(index);
        board.getTile(index).onLand(p, ctx);
    }

    @Test
    void boardMatchesTheDesign() {
        assertEquals(40, board.getSize());
        assertEquals("GO", board.getTile(0).getName());
        assertEquals("Vienna", board.getTile(1).getName());
        assertEquals("Hanoi Station", board.getTile(5).getName());
        assertEquals("Airport", board.getTile(20).getName());
        assertEquals("New York", board.getTile(39).getName());
    }

    @Test
    void landingOnUnownedTileOpensPurchase() {
        landOn(ann, 1);
        PendingDecision pd = ctx.getPendingDecision();
        assertNotNull(pd);
        assertEquals(PendingDecision.Type.BUY, pd.type());
        assertEquals(1, pd.tileIndex());
    }

    @Test
    void rentDoublesWithFullColourGroup() {
        give(bob, 1);
        PropertyTile vienna = (PropertyTile) board.getTile(1);
        int base = vienna.getRentTiers()[0];

        landOn(ann, 1);
        assertEquals(1500 - base, ann.getBalance());

        give(bob, 3);
        landOn(ann, 1);
        assertEquals(1500 - base - base * 2, ann.getBalance());
        assertEquals(1500 + base * 3, bob.getBalance());
    }

    @Test
    void railroadRentDoublesPerStation() {
        give(bob, 5);
        landOn(ann, 5);
        assertEquals(1475, ann.getBalance());
        give(bob, 17);
        give(bob, 25);
        landOn(ann, 5);
        assertEquals(1475 - 100, ann.getBalance());
    }

    @Test
    void utilityRentUsesDiceTotal() {
        give(bob, 12);
        ctx.getBank().setLastDiceTotal(7);
        landOn(ann, 12);
        assertEquals(1500 - 28, ann.getBalance());
        give(bob, 28);
        landOn(ann, 12);
        assertEquals(1500 - 28 - 70, ann.getBalance());
    }

    @Test
    void mortgagedTileChargesNoRent() {
        give(bob, 6);
        ((OwnableTile) board.getTile(6)).mortgage();
        landOn(ann, 6);
        assertEquals(1500, ann.getBalance());
    }

    @Test
    void taxCanPutPlayerIntoDebt() {
        Player poor = new HumanPlayer("c", "Cat", 30, 2);
        poor.setPosition(4);
        board.getTile(4).onLand(poor, ctx);
        assertEquals(-70, poor.getBalance());
        assertTrue(poor.getDebtTurnsRemaining() > 0);
    }

    @Test
    void landingOnGoDoesNotPayTwice() {
        ann.setPosition(38);
        ann.move(2);
        board.getTile(0).onLand(ann, ctx);
        assertEquals(1500 + Player.GO_BONUS, ann.getBalance());
    }

    @Test
    void goToJailTileJailsPlayer() {
        landOn(ann, 30);
        assertTrue(ann.isInJail());
        assertEquals(10, ann.getPosition());
    }

    @Test
    void buildingNeedsMonopolyAndHousesRaiseRent() {
        give(ann, 37);
        PropertyTile london = (PropertyTile) board.getTile(37);
        assertFalse(london.buildHouse(ctx));
        give(ann, 39);
        assertTrue(london.buildHouse(ctx));
        assertEquals(1500 - london.getHouseCost(), ann.getBalance());
        assertEquals(london.getRentTiers()[1], london.calcRent(bob, ctx));
        assertFalse(london.canMortgage());
    }
}
