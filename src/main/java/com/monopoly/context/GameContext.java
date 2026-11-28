package com.monopoly.context;

import com.monopoly.action.ActionHistory;
import com.monopoly.controller.GameConfig;
import com.monopoly.controller.PendingDecision;
import com.monopoly.interfaces.ICard;
import com.monopoly.interfaces.IGameObserver;
import com.monopoly.model.GameDifficulty;
import com.monopoly.model.board.Board;
import com.monopoly.model.card.CardDeck;
import com.monopoly.model.card.chance.TargetPlayerCard;
import com.monopoly.model.finance.Bank;
import com.monopoly.model.player.Player;
import com.monopoly.model.tile.OwnableTile;
import com.monopoly.model.tile.PropertyTile;
import com.monopoly.model.tile.Tile;
import com.monopoly.observer.GameEvent;
import com.monopoly.observer.GameEventType;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Everything tiles and cards are allowed to touch during a game:
 * board, bank, players, money movements, logging and pending decisions.
 *
 * Tiles and cards never talk to the UI directly; they call this context,
 * and the {@link com.monopoly.controller.GameController} decides what happens next.
 */
public class GameContext {

    private static final int MAX_LANDING_DEPTH = 3;

    private final Board board;
    private final Bank bank;
    private final GameConfig config;
    private final List<Player> players;
    private final ActionHistory actionHistory = new ActionHistory();
    private final List<IGameObserver> observers = new ArrayList<>();

    private long eventSeq;
    private int trapRentMultiplier = 1;
    private int landingDepth;
    private PendingDecision pendingDecision;

    public GameContext(Board board, Bank bank, List<Player> players, GameConfig config) {
        this.board = board;
        this.bank = bank;
        this.players = new ArrayList<>(players);
        this.config = config;
    }

    // ───────────────────────── accessors ─────────────────────────

    public Board getBoard() { return board; }

    public Bank getBank() { return bank; }

    public GameConfig getConfig() { return config; }

    public GameDifficulty getDifficulty() { return config.difficulty(); }

    public ActionHistory getActionHistory() { return actionHistory; }

    public List<Player> getPlayers() { return List.copyOf(players); }

    public List<Player> getActivePlayers() {
        return players.stream().filter(p -> !p.isBankrupt()).toList();
    }

    /** Other players still in the game. */
    public List<Player> getOtherPlayers(Player current) {
        return players.stream().filter(p -> p != current && !p.isBankrupt()).toList();
    }

    public Optional<Player> findPlayer(String playerId) {
        return players.stream().filter(p -> p.getId().equals(playerId)).findFirst();
    }

    public int getHousesOwnedBy(Player player) {
        return player.getProperties().stream().filter(p -> !p.hasHotel()).mapToInt(PropertyTile::getHouses).sum();
    }

    public int getHotelsOwnedBy(Player player) {
        return (int) player.getProperties().stream().filter(PropertyTile::hasHotel).count();
    }

    // ───────────────────────── events ─────────────────────────

    public void addObserver(IGameObserver observer) {
        observers.add(observer);
    }

    public void log(GameEventType type, Player player, String message) {
        GameEvent event = new GameEvent(++eventSeq, type, player == null ? null : player.getId(), message);
        actionHistory.recordAction(message);
        for (IGameObserver o : observers) {
            o.onGameEvent(event);
        }
    }

    // ───────────────────────── money ─────────────────────────

    public void payFromBank(Player player, int amount) {
        if (amount <= 0) return;
        bank.pay(player, amount);
        log(GameEventType.INFO, player, player.getName() + " receives $" + amount + ".");
    }

    /** Mandatory payment to the bank (tax, fines, cards). May put the player in debt. */
    public void payToBank(Player player, int amount, String reason) {
        if (amount <= 0) return;
        player.charge(amount);
        bank.collect(player, amount, reason);
        log(GameEventType.TAX_PAID, player, player.getName() + " pays $" + amount + " (" + reason + ").");
        checkDebt(player);
    }

    /** Mandatory payment between players (rent, cards). May put the payer in debt. */
    public void transfer(Player from, Player to, int amount, String reason) {
        if (amount <= 0 || from == to) return;
        from.charge(amount);
        to.receive(amount);
        bank.record(from.getName(), to.getName(), amount, reason);
        log(GameEventType.RENT_PAID, from, from.getName() + " pays $" + amount + " to " + to.getName() + " (" + reason + ").");
        checkDebt(from);
    }

    private void checkDebt(Player player) {
        if (player.getBalance() >= 0) return;
        boolean newDebt = player.getDebtTurnsRemaining() == 0;
        player.startDebt(config.debtGraceTurns());
        if (newDebt) {
            log(GameEventType.DEBT, player, player.getName() + " is in debt ($" + player.getBalance()
                    + "). Sell or mortgage within " + player.getDebtTurnsRemaining() + " turn(s) or go bankrupt!");
        }
    }

    public void notifyPassedGo(Player player) {
        bank.record(Bank.NAME, player.getName(), Player.GO_BONUS, "passed GO");
        log(GameEventType.PASSED_GO, player, player.getName() + " passes GO and collects $" + Player.GO_BONUS + ".");
    }

    // ───────────────────────── movement / tiles ─────────────────────────

    public void sendToJail(Player player) {
        player.goToJail();
        log(GameEventType.JAILED, player, player.getName() + " goes to jail!");
    }

    /** Resolves the tile the player currently stands on (used after cards move a player). */
    public void landOn(Player player) {
        if (landingDepth >= MAX_LANDING_DEPTH || player.isInJail()) return;
        landingDepth++;
        try {
            Tile tile = board.getTile(player.getPosition());
            log(GameEventType.MOVED, player, player.getName() + " lands on " + tile.getName() + ".");
            tile.onLand(player, this);
        } finally {
            landingDepth--;
        }
    }

    public void drawCard(Player player, CardDeck deck, String deckName) {
        ICard card = deck.draw();
        if (card == null) return;
        log(GameEventType.CARD_DRAWN, player, deckName + " — " + card.getDescription());
        card.apply(player, this);
    }

    // ───────────────────────── pending decisions ─────────────────────────

    public void offerPurchase(Player player, OwnableTile tile) {
        if (pendingDecision != null) return;
        String msg = "Buy " + tile.getName() + " for $" + tile.getPrice() + "?";
        pendingDecision = PendingDecision.buy(player.getId(), tile.getPosition(), tile.getPrice(), msg);
    }

    public void triggerAirplaneChoice(Player player, String message) {
        if (pendingDecision != null) return;
        pendingDecision = PendingDecision.airplane(player.getId(), message);
    }

    public void triggerTargetPlayerChoice(Player player, TargetPlayerCard card) {
        if (pendingDecision != null) return;
        pendingDecision = PendingDecision.target(player.getId(), card);
    }

    public PendingDecision getPendingDecision() { return pendingDecision; }

    public void clearPendingDecision() { pendingDecision = null; }

    // ───────────────────────── traps ─────────────────────────

    public void setTrapRentMultiplier(int trapRentMultiplier) {
        this.trapRentMultiplier = Math.max(1, trapRentMultiplier);
    }

    public int getTrapRentMultiplier() { return trapRentMultiplier; }

    public void resetTrapRentMultiplier() { this.trapRentMultiplier = 1; }
}
