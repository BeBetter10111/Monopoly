package com.monopoly.controller;

import com.monopoly.action.BuildHouseAction;
import com.monopoly.action.BuyPropertyAction;
import com.monopoly.action.MortgageAction;
import com.monopoly.action.RedeemAction;
import com.monopoly.action.SellHouseAction;
import com.monopoly.context.GameContext;
import com.monopoly.dice.Dice;
import com.monopoly.interfaces.IAction;
import com.monopoly.interfaces.IGameObserver;
import com.monopoly.model.board.Board;
import com.monopoly.model.board.BoardFactory;
import com.monopoly.model.card.CardFactory;
import com.monopoly.model.finance.Bank;
import com.monopoly.model.player.Player;
import com.monopoly.model.tile.OwnableTile;
import com.monopoly.model.tile.PropertyTile;
import com.monopoly.model.tile.Tile;
import com.monopoly.model.trap.Trap;
import com.monopoly.model.trap.TrapEffect;
import com.monopoly.model.trap.TrapType;
import com.monopoly.model.GameDifficulty;
import com.monopoly.observer.GameEventType;

import java.util.Comparator;
import java.util.List;
import java.util.Random;

/**
 * The game engine: a turn state machine.
 *
 * <pre>
 * WAITING_ROLL ──ROLL──► move, trap, tile.onLand()
 *      ▲                    │
 *      │        pending?  ──┴── yes ─► AWAITING_DECISION ──BUY/DECLINE/CHOOSE_*──┐
 *      │                    no                                                    │
 *      │                    ▼                                                     │
 *      │               POST_ROLL ◄─────────────────────────────────────────────────┘
 *      │      (build / sell / mortgage / redeem / trap, ROLL again on doubles)
 *      └──── END_TURN ──────┘                 last player standing → GAME_OVER
 * </pre>
 *
 * Every request goes through {@link #handle}, which checks that it is the player's turn and that the
 * action is allowed in the current phase. Humans and bots use exactly the same entry point.
 */
public class GameController {

    private final GameConfig config;
    private final GameContext context;
    private final TurnManager turnManager;
    private final Dice dice;
    private final HardModeService hardModeService = new HardModeService();

    private TurnPhase phase = TurnPhase.WAITING_ROLL;
    private boolean canRollAgain;
    private int[] lastRoll = {0, 0};
    private int actionsThisTurn;
    private Player winner;
    private boolean started;

    public GameController(GameConfig config, List<Player> players) {
        this(config, players, new Dice(), new Random());
    }

    public GameController(GameConfig config, List<Player> players, Dice dice, Random random) {
        if (players.size() < 2) throw new IllegalArgumentException("A game needs at least 2 players");
        this.config = config;
        this.dice = dice;
        Board board = BoardFactory.createStandardBoard(
                CardFactory.createChanceDeck(random), CardFactory.createCommunityChestDeck(random));
        this.context = new GameContext(board, new Bank(), players, config);
        this.turnManager = new TurnManager(players);
        players.forEach(board::addPlayer);
    }

    public void addObserver(IGameObserver observer) {
        context.addObserver(observer);
    }

    public synchronized void start() {
        if (started) return;
        started = true;
        context.log(GameEventType.GAME_STARTED, null, "Game started with " + turnManager.getPlayers().size()
                + " players (" + config.difficulty() + " mode, $" + config.initialCapital() + " each).");
        beginTurn();
    }

    // ═════════════════════════ entry point ═════════════════════════

    public synchronized void handle(String playerId, GameCommand command) {
        if (!started) throw new GameRuleException("The game has not started yet.");
        if (phase == TurnPhase.GAME_OVER) throw new GameRuleException("The game is over.");
        if (command == null || command.type() == null) throw new GameRuleException("Missing action.");

        Player player = context.findPlayer(playerId)
                .orElseThrow(() -> new GameRuleException("Unknown player."));
        if (player != getCurrentPlayer()) throw new GameRuleException("It is not your turn.");

        actionsThisTurn++;
        switch (command.type()) {
            case ROLL -> roll(player);
            case BUY -> buy(player);
            case DECLINE_BUY -> declineBuy(player);
            case CHOOSE_TILE -> chooseTile(player, command.tileIndex());
            case CHOOSE_PLAYER -> choosePlayer(player, command.targetPlayerId(), !Boolean.FALSE.equals(command.forward()));
            case PAY_BAIL -> payBail(player);
            case USE_JAIL_CARD -> useJailCard(player);
            case USE_SWAP_CARD -> useSwapCard(player, command.targetPlayerId());
            case BUILD_HOUSE -> manage(player, command.tileIndex(), command.type());
            case SELL_HOUSE -> manage(player, command.tileIndex(), command.type());
            case MORTGAGE -> manage(player, command.tileIndex(), command.type());
            case REDEEM -> manage(player, command.tileIndex(), command.type());
            case PLACE_TRAP -> placeTrap(player, command.tileIndex(), command.trapType());
            case END_TURN -> endTurn(player);
            case DECLARE_BANKRUPTCY -> declareBankruptcy(player);
        }
    }

    // ═════════════════════════ turn flow ═════════════════════════

    private void beginTurn() {
        // Frozen players lose their turn. Loop is bounded: every skip lowers a freeze counter.
        for (int guard = 0; guard < 50; guard++) {
            Player player = getCurrentPlayer();
            phase = TurnPhase.WAITING_ROLL;
            canRollAgain = false;
            actionsThisTurn = 0;
            dice.resetConsecutiveDoubles();
            context.clearPendingDecision();

            if (config.maxTurns() > 0 && turnManager.getTurnNumber() > config.maxTurns()) {
                finishByTurnLimit();
                return;
            }
            if (!player.isFrozen()) {
                String extra = player.isInJail() ? " (in jail)" : "";
                context.log(GameEventType.TURN_STARTED, player, "Turn " + turnManager.getTurnNumber() + ": " + player.getName() + extra + ".");
                return;
            }
            player.decrementFrozenTurns();
            context.log(GameEventType.TURN_SKIPPED, player, player.getName() + " is frozen and skips this turn.");
            turnManager.advance();
        }
    }

    private void roll(Player player) {
        boolean allowed = phase == TurnPhase.WAITING_ROLL || (phase == TurnPhase.POST_ROLL && canRollAgain);
        if (!allowed) throw new GameRuleException("You cannot roll now.");

        lastRoll = dice.roll();
        int total = lastRoll[0] + lastRoll[1];
        context.getBank().setLastDiceTotal(total);
        context.log(GameEventType.DICE_ROLLED, player, player.getName() + " rolls " + lastRoll[0] + " + " + lastRoll[1]
                + " = " + total + (dice.isDouble() ? " (doubles!)" : "") + ".");

        if (player.isInJail()) {
            rollInJail(player, total);
            return;
        }
        if (dice.isDouble() && dice.getConsecutiveDoubles() >= 3) {
            context.log(GameEventType.INFO, player, "Three doubles in a row!");
            context.sendToJail(player);
            canRollAgain = false;
            phase = TurnPhase.POST_ROLL;
            return;
        }
        canRollAgain = dice.isDouble();
        moveAndResolve(player, total);
    }

    private void rollInJail(Player player, int total) {
        canRollAgain = false;
        if (dice.isDouble()) {
            releaseFromJail(player, "rolled doubles");
            dice.resetConsecutiveDoubles();
            moveAndResolve(player, total);
            return;
        }
        player.incrementJailTurns();
        if (player.getJailTurns() >= config.maxJailTurns()) {
            context.payToBank(player, config.bailAmount(), "bail");
            releaseFromJail(player, "paid bail after " + config.maxJailTurns() + " tries");
            moveAndResolve(player, total);
            return;
        }
        context.log(GameEventType.INFO, player, player.getName() + " stays in jail ("
                + player.getJailTurns() + "/" + config.maxJailTurns() + ").");
        phase = TurnPhase.POST_ROLL;
    }

    private void moveAndResolve(Player player, int steps) {
        if (player.move(steps)) {
            context.notifyPassedGo(player);
        }
        Tile tile = context.getBoard().getTile(player.getPosition());
        context.log(GameEventType.MOVED, player, player.getName() + " moves to " + tile.getName() + ".");

        context.resetTrapRentMultiplier();
        Trap trap = tile.hasTrap() ? tile.getTrap() : null;
        if (trap != null && trap.getOwner() != player && !trap.getOwner().isBankrupt()) {
            TrapEffect effect = trap.trigger(player, config.difficulty());
            tile.removeTrap();
            context.setTrapRentMultiplier(effect.getRentMultiplier());
            if (effect.getExtraTurnsPenalty() > 0) player.reduceDebtTurns(effect.getExtraTurnsPenalty());
            context.log(GameEventType.TRAP_TRIGGERED, player, player.getName() + " triggers " + trap.getOwner().getName()
                    + "'s " + trap.getDescription() + " on " + tile.getName() + "!");
        }
        tile.onLand(player, context);
        context.resetTrapRentMultiplier();
        afterResolution(player);
    }

    /** Decides the next phase once the current tile / card / choice has been resolved. */
    private void afterResolution(Player player) {
        if (player.isInJail()) canRollAgain = false;
        phase = context.getPendingDecision() != null ? TurnPhase.AWAITING_DECISION : TurnPhase.POST_ROLL;
    }

    private void endTurn(Player player) {
        requirePhase(TurnPhase.POST_ROLL, "You cannot end your turn yet.");
        if (canRollAgain) throw new GameRuleException("You rolled doubles - roll again first.");
        finishTurn(player);
    }

    private void finishTurn(Player player) {
        // Custom rule: mortgages must be redeemed within MORTGAGE_TURN_LIMIT of the owner's turns.
        for (OwnableTile tile : List.copyOf(player.getOwnedTiles())) {
            if (tile.tickMortgage()) {
                tile.releaseToBank();
                context.log(GameEventType.MORTGAGE_EXPIRED, player, player.getName() + " did not redeem "
                        + tile.getName() + " in time - it goes back to the bank.");
            }
        }
        // Custom rule: a player in debt has a few turns to get back above $0.
        if (player.getBalance() < 0) {
            if (player.tickDebt()) {
                bankrupt(player, "could not pay their debts in time");
            } else {
                context.log(GameEventType.DEBT, player, player.getName() + " is still in debt ($" + player.getBalance()
                        + "), " + player.getDebtTurnsRemaining() + " turn(s) left.");
            }
        } else {
            player.tickDebt();
        }

        if (checkGameOver()) return;
        turnManager.advance();
        beginTurn();
    }

    // ═════════════════════════ decisions ═════════════════════════

    private void buy(Player player) {
        PendingDecision pending = requirePending(PendingDecision.Type.BUY);
        OwnableTile tile = (OwnableTile) context.getBoard().getTile(pending.tileIndex());
        if (!new BuyPropertyAction(tile).execute(player, context)) {
            throw new GameRuleException("You cannot afford " + tile.getName() + ".");
        }
        context.clearPendingDecision();
        afterResolution(player);
    }

    private void declineBuy(Player player) {
        PendingDecision pending = requirePending(PendingDecision.Type.BUY);
        Tile tile = context.getBoard().getTile(pending.tileIndex());
        context.log(GameEventType.PROPERTY_DECLINED, player, player.getName() + " does not buy " + tile.getName() + ".");
        context.clearPendingDecision();
        afterResolution(player);
    }

    private void chooseTile(Player player, Integer tileIndex) {
        requirePending(PendingDecision.Type.AIRPLANE);
        if (tileIndex == null || tileIndex < 0 || tileIndex >= context.getBoard().getSize()) {
            throw new GameRuleException("Pick a tile on the board.");
        }
        context.clearPendingDecision();
        if (player.advanceTo(tileIndex)) {
            context.notifyPassedGo(player);
        }
        context.log(GameEventType.MOVED, player, player.getName() + " flies to "
                + context.getBoard().getTile(tileIndex).getName() + ".");
        context.getBoard().getTile(tileIndex).onLand(player, context);
        afterResolution(player);
    }

    private void choosePlayer(Player player, String targetId, boolean forward) {
        PendingDecision pending = requirePending(PendingDecision.Type.TARGET_PLAYER);
        Player target = context.findPlayer(targetId == null ? "" : targetId)
                .filter(p -> p != player && !p.isBankrupt())
                .orElseThrow(() -> new GameRuleException("Pick another player who is still in the game."));
        context.clearPendingDecision();
        pending.card().applyTo(player, target, forward, context);
        afterResolution(player);
    }

    // ═════════════════════════ jail ═════════════════════════

    private void payBail(Player player) {
        requireInJailBeforeRoll(player);
        if (!player.spend(config.bailAmount())) {
            throw new GameRuleException("You need $" + config.bailAmount() + " to pay bail.");
        }
        context.getBank().collect(player, config.bailAmount(), "bail");
        releaseFromJail(player, "paid $" + config.bailAmount() + " bail");
    }

    private void useJailCard(Player player) {
        requireInJailBeforeRoll(player);
        if (!player.useJailFreeCard()) throw new GameRuleException("You have no Get Out of Jail Free card.");
        releaseFromJail(player, "used a Get Out of Jail Free card");
    }

    private void useSwapCard(Player player, String targetId) {
        requireInJailBeforeRoll(player);
        if (config.difficulty() != GameDifficulty.HARD) throw new GameRuleException("Swap cards are a Hard mode rule.");
        Player target = context.findPlayer(targetId == null ? "" : targetId)
                .orElseThrow(() -> new GameRuleException("Pick a player to swap with."));
        if (!hardModeService.tryUseSwapCardFromJail(player, target, context)) {
            throw new GameRuleException("You cannot swap with that player.");
        }
        canRollAgain = false;
        phase = TurnPhase.POST_ROLL;
    }

    private void releaseFromJail(Player player, String how) {
        player.setInJail(false);
        context.log(GameEventType.RELEASED_FROM_JAIL, player, player.getName() + " leaves jail (" + how + ").");
    }

    private void requireInJailBeforeRoll(Player player) {
        requirePhase(TurnPhase.WAITING_ROLL, "Only before rolling.");
        if (!player.isInJail()) throw new GameRuleException("You are not in jail.");
    }

    // ═════════════════════════ property management ═════════════════════════

    private void manage(Player player, Integer tileIndex, ActionType type) {
        requireManagementAllowed();
        OwnableTile tile = ownedTile(player, tileIndex);

        IAction action;
        String failure;
        switch (type) {
            case BUILD_HOUSE -> {
                PropertyTile street = asStreet(tile);
                action = new BuildHouseAction(street);
                failure = street.canBuildHouse()
                        ? "Not enough money (or no buildings left in the bank)."
                        : "You need the whole colour group (none mortgaged) and at most a hotel.";
            }
            case SELL_HOUSE -> {
                action = new SellHouseAction(asStreet(tile));
                failure = "There is nothing to sell on " + tile.getName() + ".";
            }
            case MORTGAGE -> {
                action = new MortgageAction(tile);
                failure = tile.isMortgaged() ? "Already mortgaged." : "Sell the buildings on " + tile.getName() + " first.";
            }
            case REDEEM -> {
                action = new RedeemAction(tile);
                failure = tile.isMortgaged() ? "You need $" + tile.getRedeemCost() + " to redeem." : "It is not mortgaged.";
            }
            default -> throw new GameRuleException("Unsupported action.");
        }
        if (!action.execute(player, context)) throw new GameRuleException(failure);
    }

    private void placeTrap(Player player, Integer tileIndex, TrapType trapType) {
        requireManagementAllowed();
        if (trapType == null) throw new GameRuleException("Pick a trap type.");
        OwnableTile tile = ownedTile(player, tileIndex);
        if (tile.hasTrap()) throw new GameRuleException("There is already a trap on " + tile.getName() + ".");
        boolean hasActiveTrap = context.getBoard().getTiles().stream()
                .anyMatch(t -> t.hasTrap() && t.getTrap().getOwner() == player);
        if (hasActiveTrap) throw new GameRuleException("You can only have one active trap at a time.");
        if (!player.spend(config.trapCost())) throw new GameRuleException("A trap costs $" + config.trapCost() + ".");

        context.getBank().collect(player, config.trapCost(), "trap");
        tile.placeTrap(trapType.create(player, tile.getPosition()));
        context.log(GameEventType.TRAP_PLACED, player, player.getName() + " hides a trap on " + tile.getName() + ".");
    }

    private void requireManagementAllowed() {
        boolean ok = phase == TurnPhase.WAITING_ROLL || phase == TurnPhase.POST_ROLL
                || (phase == TurnPhase.AWAITING_DECISION && isPending(PendingDecision.Type.BUY));
        if (!ok) throw new GameRuleException("Finish your current choice first.");
    }

    private OwnableTile ownedTile(Player player, Integer tileIndex) {
        if (tileIndex == null || tileIndex < 0 || tileIndex >= context.getBoard().getSize()) {
            throw new GameRuleException("Pick a tile on the board.");
        }
        Tile tile = context.getBoard().getTile(tileIndex);
        if (!(tile instanceof OwnableTile ownable) || ownable.getOwner() != player) {
            throw new GameRuleException("You do not own " + tile.getName() + ".");
        }
        return ownable;
    }

    private static PropertyTile asStreet(OwnableTile tile) {
        if (tile instanceof PropertyTile street) return street;
        throw new GameRuleException("You can only build on colour-group streets.");
    }

    // ═════════════════════════ bankruptcy / end ═════════════════════════

    private void declareBankruptcy(Player player) {
        if (player.getBalance() >= 0) throw new GameRuleException("You are not in debt.");
        context.clearPendingDecision();
        bankrupt(player, "declared bankruptcy");
        if (checkGameOver()) return;
        turnManager.advance();
        beginTurn();
    }

    private void bankrupt(Player player, String reason) {
        for (OwnableTile tile : List.copyOf(player.getOwnedTiles())) {
            tile.releaseToBank();
        }
        for (Tile tile : context.getBoard().getTiles()) {
            if (tile.getTrap() != null && tile.getTrap().getOwner() == player) tile.removeTrap();
        }
        player.markBankrupt();
        context.log(GameEventType.BANKRUPT, player, player.getName() + " is bankrupt (" + reason + ").");
    }

    private boolean checkGameOver() {
        List<Player> active = context.getActivePlayers();
        if (active.size() > 1) return false;
        winner = active.isEmpty() ? null : active.get(0);
        phase = TurnPhase.GAME_OVER;
        context.clearPendingDecision();
        context.log(GameEventType.GAME_OVER, winner,
                winner == null ? "Game over." : "Game over! " + winner.getName() + " wins!");
        return true;
    }

    private void finishByTurnLimit() {
        winner = context.getActivePlayers().stream()
                .max(Comparator.comparingInt(Player::getNetWorth))
                .orElse(null);
        phase = TurnPhase.GAME_OVER;
        context.log(GameEventType.GAME_OVER, winner, "Turn limit reached. "
                + (winner == null ? "" : winner.getName() + " wins with the highest net worth!"));
    }

    // ═════════════════════════ helpers / getters ═════════════════════════

    private void requirePhase(TurnPhase expected, String message) {
        if (phase != expected) throw new GameRuleException(message);
    }

    private PendingDecision requirePending(PendingDecision.Type type) {
        PendingDecision pending = context.getPendingDecision();
        if (phase != TurnPhase.AWAITING_DECISION || pending == null || pending.type() != type) {
            throw new GameRuleException("There is no such choice to make right now.");
        }
        return pending;
    }

    private boolean isPending(PendingDecision.Type type) {
        PendingDecision pending = context.getPendingDecision();
        return pending != null && pending.type() == type;
    }

    public synchronized Player getCurrentPlayer() { return turnManager.getCurrentPlayer(); }

    public synchronized TurnPhase getPhase() { return phase; }

    public synchronized boolean canRollAgain() { return canRollAgain; }

    public synchronized int[] getLastRoll() { return lastRoll.clone(); }

    public synchronized Player getWinner() { return winner; }

    public synchronized int getTurnNumber() { return turnManager.getTurnNumber(); }

    public synchronized int getActionsThisTurn() { return actionsThisTurn; }

    public synchronized PendingDecision getPendingDecision() { return context.getPendingDecision(); }

    public boolean isGameOver() { return getPhase() == TurnPhase.GAME_OVER; }

    public GameConfig getConfig() { return config; }

    public GameContext getContext() { return context; }

    public List<Player> getPlayers() { return turnManager.getPlayers(); }
}
