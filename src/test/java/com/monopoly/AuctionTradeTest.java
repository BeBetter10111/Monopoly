package com.monopoly;

import com.monopoly.controller.ActionType;
import com.monopoly.controller.BotTurnHandler;
import com.monopoly.controller.GameCommand;
import com.monopoly.controller.GameConfig;
import com.monopoly.controller.GameController;
import com.monopoly.controller.GameRuleException;
import com.monopoly.controller.TradeRequest;
import com.monopoly.controller.TurnPhase;
import com.monopoly.model.GameDifficulty;
import com.monopoly.model.player.AIPlayer;
import com.monopoly.model.player.HumanPlayer;
import com.monopoly.model.player.Player;
import com.monopoly.model.tile.OwnableTile;
import com.monopoly.model.tile.PropertyTile;
import com.monopoly.strategy.AggressiveBuyStrategy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class AuctionTradeTest {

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
        game = new GameController(GameConfig.forDifficulty(GameDifficulty.EASY), List.of(ann, bob, cat), dice, new Random(3));
        game.start();
    }

    private OwnableTile tile(int i) {
        return (OwnableTile) game.getContext().getBoard().getTile(i);
    }

    private void give(Player p, int i) {
        tile(i).setOwner(p);
        p.addOwnedTile(tile(i));
    }

    private void annLandsOnBangkokAndDeclines() {
        dice.queue(2, 4); // 6 → Bangkok
        game.handle("a", GameCommand.of(ActionType.ROLL));
        game.handle("a", GameCommand.of(ActionType.DECLINE_BUY));
        assertEquals(TurnPhase.AUCTION, game.getPhase());
    }

    // ───────── auctions ─────────

    @Test
    void highestBidWinsAndPaysOwnBid() {
        annLandsOnBangkokAndDeclines();
        game.handle("b", GameCommand.bid(80));   // off-turn bid is allowed
        game.handle("a", GameCommand.bid(60));
        game.handle("c", GameCommand.bid(0));

        assertEquals(TurnPhase.POST_ROLL, game.getPhase());
        assertEquals(bob, tile(6).getOwner());
        assertEquals(1420, bob.getBalance());
        assertEquals(1500, ann.getBalance());
    }

    @Test
    void tieGoesToPlayerFirstInTurnOrder() {
        annLandsOnBangkokAndDeclines();
        game.handle("c", GameCommand.bid(50));
        game.handle("b", GameCommand.bid(50));
        game.handle("a", GameCommand.bid(10));
        assertEquals(bob, tile(6).getOwner());
    }

    @Test
    void nobodyBiddingLeavesTileWithBank() {
        annLandsOnBangkokAndDeclines();
        for (String id : List.of("a", "b", "c")) game.handle(id, GameCommand.bid(0));
        assertNull(tile(6).getOwner());
        assertEquals(TurnPhase.POST_ROLL, game.getPhase());
    }

    @Test
    void bidRules() {
        annLandsOnBangkokAndDeclines();
        assertThrows(GameRuleException.class, () -> game.handle("b", GameCommand.bid(5000)));
        assertThrows(GameRuleException.class, () -> game.handle("b", GameCommand.bid(-1)));
        game.handle("b", GameCommand.bid(10));
        assertThrows(GameRuleException.class, () -> game.handle("b", GameCommand.bid(20)));
        assertThrows(GameRuleException.class, () -> game.handle("a", GameCommand.of(ActionType.END_TURN)));
    }

    @Test
    void playerInDebtCanStillPass() {
        bob.charge(2000);
        annLandsOnBangkokAndDeclines();
        game.handle("b", GameCommand.bid(0));
        assertThrows(GameRuleException.class, () -> game.handle("c", GameCommand.bid(9999)));
    }

    @Test
    void timeoutTreatsMissingBidsAsPass() {
        annLandsOnBangkokAndDeclines();
        long id = game.getAuction().getId();
        game.handle("c", GameCommand.bid(30));
        assertFalse(game.forceCloseAuction(id + 99));
        assertTrue(game.forceCloseAuction(id));
        assertEquals(cat, tile(6).getOwner());
        assertFalse(game.forceCloseAuction(id));
    }

    @Test
    void botsBidAccordingToStrategy() {
        AIPlayer bot = new AIPlayer("x", "Bot", 1500, 0, new AggressiveBuyStrategy());
        Player human = new HumanPlayer("h", "Hu", 1500, 1);
        FixedDice d = new FixedDice().queue(2, 4);
        GameController g = new GameController(GameConfig.forDifficulty(GameDifficulty.EASY), List.of(human, bot), d, new Random(1));
        g.start();
        g.handle("h", GameCommand.of(ActionType.ROLL));
        g.handle("h", GameCommand.of(ActionType.DECLINE_BUY));

        BotTurnHandler.BotMove move = new BotTurnHandler().nextBotMove(g).orElseThrow();
        assertEquals(bot, move.bot());
        assertEquals(ActionType.BID, move.command().type());
        assertEquals(90, move.command().amount()); // 90% of $100
    }

    // ───────── trades ─────────

    @Test
    void acceptedTradeSwapsTilesAndCash() {
        give(ann, 1);
        give(bob, 3);
        game.handle("a", GameCommand.proposeTrade(new TradeRequest("b", List.of(1), 50, List.of(3), 0)));
        assertNotNull(game.getOpenTrade());

        game.handle("b", GameCommand.of(ActionType.ACCEPT_TRADE)); // answered off-turn
        assertNull(game.getOpenTrade());
        assertEquals(bob, tile(1).getOwner());
        assertEquals(ann, tile(3).getOwner());
        assertEquals(1450, ann.getBalance());
        assertEquals(1550, bob.getBalance());
        assertTrue(bob.getOwnedTiles().contains(tile(1)));
        assertFalse(ann.getOwnedTiles().contains(tile(1)));
    }

    @Test
    void rejectedAndCancelledTrades() {
        give(ann, 1);
        game.handle("a", GameCommand.proposeTrade(new TradeRequest("c", List.of(1), 0, List.of(), 100)));
        assertThrows(GameRuleException.class, () -> game.handle("b", GameCommand.of(ActionType.ACCEPT_TRADE)));
        game.handle("c", GameCommand.of(ActionType.REJECT_TRADE));
        assertEquals(ann, tile(1).getOwner());

        game.handle("a", GameCommand.proposeTrade(new TradeRequest("c", List.of(1), 0, List.of(), 100)));
        assertThrows(GameRuleException.class,
                () -> game.handle("a", GameCommand.proposeTrade(new TradeRequest("b", List.of(1), 0, List.of(), 1))));
        game.handle("a", GameCommand.of(ActionType.CANCEL_TRADE));
        assertNull(game.getOpenTrade());
    }

    @Test
    void cannotTradeOthersTilesOrBuiltGroups() {
        give(bob, 6);
        assertThrows(GameRuleException.class,
                () -> game.handle("a", GameCommand.proposeTrade(new TradeRequest("b", List.of(6), 0, List.of(), 0))));

        give(ann, 37);
        give(ann, 39);
        assertTrue(((PropertyTile) tile(37)).buildHouse(game.getContext()));
        assertThrows(GameRuleException.class,
                () -> game.handle("a", GameCommand.proposeTrade(new TradeRequest("b", List.of(39), 0, List.of(), 100))));
    }

    @Test
    void openTradeExpiresAtEndOfTurn() {
        give(ann, 1);
        dice.queue(1, 2); // 3 → Phnom Penh
        game.handle("a", GameCommand.of(ActionType.ROLL));
        game.handle("a", GameCommand.proposeTrade(new TradeRequest("b", List.of(1), 0, List.of(), 40)));
        GameControllerTest.declineAndPass(game, "a");
        game.handle("a", GameCommand.of(ActionType.END_TURN));
        assertNull(game.getOpenTrade());
    }

    @Test
    void botAcceptsOnlyGoodTrades() {
        AIPlayer bot = new AIPlayer("x", "Bot", 1500, 1, new AggressiveBuyStrategy());
        Player human = new HumanPlayer("h", "Hu", 1500, 0);
        GameController g = new GameController(GameConfig.forDifficulty(GameDifficulty.EASY), List.of(human, bot), new FixedDice(), new Random(1));
        g.start();
        OwnableTile vienna = (OwnableTile) g.getContext().getBoard().getTile(1);
        vienna.setOwner(bot);
        bot.addOwnedTile(vienna);
        BotTurnHandler brain = new BotTurnHandler();

        g.handle("h", GameCommand.proposeTrade(new TradeRequest("x", List.of(), 10, List.of(1), 0)));
        assertEquals(ActionType.REJECT_TRADE, brain.nextBotMove(g).orElseThrow().command().type());
        g.handle("x", GameCommand.of(ActionType.REJECT_TRADE));

        g.handle("h", GameCommand.proposeTrade(new TradeRequest("x", List.of(), 100, List.of(1), 0)));
        assertEquals(ActionType.ACCEPT_TRADE, brain.nextBotMove(g).orElseThrow().command().type());
    }
}
