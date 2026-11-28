package com.monopoly.model.player;

import com.monopoly.interfaces.IPlayer;
import com.monopoly.model.tile.OwnableTile;
import com.monopoly.model.tile.PropertyTile;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Lớp cha của mọi người chơi. Abstract để không thể khởi tạo trực tiếp mà phải thông qua lớp con
 * ({@link HumanPlayer}, {@link AIPlayer}).
 *
 * Money rules:
 *  - {@link #spend(int)} is a voluntary payment (buy, build, bail): it is refused if the player cannot afford it.
 *  - {@link #charge(int)} is a mandatory payment (rent, tax, cards): the balance may go negative (= in debt).
 */
public abstract class Player implements IPlayer {

    public static final int BOARD_SIZE = 40;
    public static final int GO_BONUS = 200; // nhận $200 nếu đi qua hoặc đứng tại ô Go
    public static final int JAIL_POSITION = 10;

    protected final String id;
    protected final String name;
    protected final int tokenIndex;
    protected int balance;
    protected int position;
    protected int frozenTurns;
    protected boolean inJail;
    protected int jailTurns;
    protected int debtTurnsRemaining;
    protected int jailFreeCards;
    protected int hardModeSwapCards;
    protected boolean bankrupt;
    protected final List<OwnableTile> ownedTiles = new ArrayList<>();

    protected Player(String id, String name, int initialBalance, int tokenIndex) {
        this.id = id;
        this.name = name;
        this.balance = initialBalance; // lưu số tiền ban đầu
        this.tokenIndex = tokenIndex;
        this.position = 0;             // tất cả bắt đầu tại ô GO
    }

    // ───────────────────────── identity ─────────────────────────

    @Override
    public String getId() { return id; }

    @Override
    public String getName() { return name; }

    public int getTokenIndex() { return tokenIndex; }

    @Override
    public abstract boolean isBot();

    // ───────────────────────── movement ─────────────────────────

    @Override
    public int getPosition() { return position; }

    public void setPosition(int position) {
        this.position = Math.floorMod(position, BOARD_SIZE);
    }

    /**
     * Moves the player. Moving forward past (or onto) GO pays the GO bonus.
     */
    @Override
    public boolean move(int steps) {
        int raw = position + steps;
        boolean passGo = steps > 0 && raw >= BOARD_SIZE;
        position = Math.floorMod(raw, BOARD_SIZE);
        if (passGo) {
            balance += GO_BONUS;
        }
        return passGo;
    }

    /**
     * Moves directly to a tile, always forward around the board (used by cards and the airplane).
     *
     * @return true if GO was passed on the way
     */
    public boolean advanceTo(int target) {
        int steps = Math.floorMod(target - position, BOARD_SIZE);
        if (steps == 0) return false;
        return move(steps);
    }

    // ───────────────────────── money ─────────────────────────

    @Override
    public int getBalance() { return balance; }

    public void addBalance(int amount) {
        if (amount > 0) balance += amount;
    }

    public void receive(int amount) {
        addBalance(amount);
    }

    /**
     * Voluntary payment. Refused when the player cannot afford it.
     */
    public boolean spend(int amount) {
        if (amount < 0) return false;
        if (balance < amount) return false;
        balance -= amount;
        return true;
    }

    /** Kept for compatibility with older code: same as {@link #spend(int)}. */
    public boolean deductBalance(int amount) {
        return spend(amount);
    }

    /**
     * Mandatory payment. The balance may become negative, which puts the player in debt.
     */
    public void charge(int amount) {
        if (amount > 0) balance -= amount;
    }

    public boolean isInDebt() { return balance < 0 && !bankrupt; }

    public int getDebtTurnsRemaining() { return debtTurnsRemaining; }

    public void startDebt(int graceTurns) {
        if (debtTurnsRemaining <= 0) debtTurnsRemaining = Math.max(1, graceTurns);
    }

    /** Hard-mode trap penalty: less time to repay. */
    public void reduceDebtTurns(int turns) {
        if (debtTurnsRemaining > 0) debtTurnsRemaining = Math.max(1, debtTurnsRemaining - turns);
    }

    /** @return true if the grace period has run out while the player is still in debt */
    public boolean tickDebt() {
        if (balance >= 0) {
            debtTurnsRemaining = 0;
            return false;
        }
        if (debtTurnsRemaining > 0) debtTurnsRemaining--;
        return debtTurnsRemaining == 0;
    }

    // ───────────────────────── properties ─────────────────────────

    public void addOwnedTile(OwnableTile tile) {
        if (tile != null && !ownedTiles.contains(tile)) ownedTiles.add(tile);
    }

    public void removeOwnedTile(OwnableTile tile) {
        ownedTiles.remove(tile);
    }

    /** Every tile this player owns (streets, stations, utilities). */
    public List<OwnableTile> getOwnedTiles() {
        return Collections.unmodifiableList(ownedTiles);
    }

    /** Only the colour-group streets this player owns. */
    public List<PropertyTile> getProperties() {
        return ownedTiles.stream()
                .filter(PropertyTile.class::isInstance)
                .map(PropertyTile.class::cast)
                .toList();
    }

    public long countOwned(Class<? extends OwnableTile> type) {
        return ownedTiles.stream().filter(type::isInstance).count();
    }

    /** Cash + mortgage value of everything owned, used to rank players. */
    public int getNetWorth() {
        int worth = balance;
        for (OwnableTile t : ownedTiles) {
            if (!t.isMortgaged()) worth += t.getMortgageValue();
            if (t instanceof PropertyTile p) worth += p.getHouses() * p.getHouseCost() / 2;
        }
        return worth;
    }

    // ───────────────────────── status effects ─────────────────────────

    public int getFrozenTurns() { return frozenTurns; }

    public void setFrozenTurns(int turns) { this.frozenTurns = Math.max(0, turns); }

    public void decrementFrozenTurns() {
        if (frozenTurns > 0) frozenTurns--;
    }

    public boolean isFrozen() { return frozenTurns > 0; }

    public boolean isInJail() { return inJail; }

    public void setInJail(boolean inJail) {
        this.inJail = inJail;
        if (!inJail) jailTurns = 0;
    }

    public int getJailTurns() { return jailTurns; }

    public void setJailTurns(int jailTurns) { this.jailTurns = Math.max(0, jailTurns); }

    public void incrementJailTurns() { jailTurns++; }

    public void goToJail() {
        position = JAIL_POSITION;
        inJail = true;
        jailTurns = 0;
    }

    public void addJailFreeCard() { jailFreeCards++; }

    /** Old misspelled name kept so existing card code keeps compiling. */
    public void addJaillFreeCard() { addJailFreeCard(); }

    public int getJailFreeCards() { return jailFreeCards; }

    public boolean useJailFreeCard() {
        if (jailFreeCards <= 0) return false;
        jailFreeCards--;
        return true;
    }

    public void addHardModeSwapCard() { hardModeSwapCards++; }

    public int getHardModeSwapCards() { return hardModeSwapCards; }

    public boolean useHardModeSwapCard() {
        if (hardModeSwapCards <= 0) return false;
        hardModeSwapCards--;
        return true;
    }

    public boolean isBankrupt() { return bankrupt; }

    public void markBankrupt() {
        bankrupt = true;
        inJail = false;
        frozenTurns = 0;
        debtTurnsRemaining = 0;
    }

    @Override
    public String toString() {
        return name + " ($" + balance + ", tile " + position + ")";
    }
}
