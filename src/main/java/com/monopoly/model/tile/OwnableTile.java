package com.monopoly.model.tile;

import com.monopoly.context.GameContext;
import com.monopoly.model.player.Player;
import com.monopoly.observer.GameEventType;

/**
 * Base class for every tile that can be bought: streets ({@link PropertyTile}),
 * stations ({@link RailroadTile}) and utilities ({@link UtilityTile}).
 *
 * Template method: {@link #onLand} is shared, subclasses only say how rent is calculated.
 */
public abstract class OwnableTile extends Tile {

    protected static final int MORTGAGE_RATE = 50;       // nhận 50% giá khi thế chấp
    protected static final int REDEEM_RATE = 55;         // trả 55% giá để chuộc
    public static final int MORTGAGE_TURN_LIMIT = 3;     // custom rule: phải chuộc trong 3 lượt

    private final int price;
    private Player owner;
    private boolean mortgaged;
    private int mortgageTurnsLeft;

    protected OwnableTile(int position, String name, int price) {
        super(position, name);
        this.price = price;
    }

    /** Rent before any trap multiplier is applied. */
    public abstract int calcRent(Player lander, GameContext context);

    @Override
    public void onLand(Player player, GameContext context) {
        if (owner == null) {
            context.offerPurchase(player, this);
            return;
        }
        if (owner == player) {
            return;
        }
        if (mortgaged) {
            context.log(GameEventType.INFO, player, name + " is mortgaged - no rent.");
            return;
        }
        int rent = calcRent(player, context) * context.getTrapRentMultiplier();
        context.transfer(player, owner, rent, "rent for " + name);
    }

    // ───────────────────────── ownership ─────────────────────────

    public void setOwner(Player owner) { this.owner = owner; }

    public Player getOwner() { return owner; }

    public boolean isOwned() { return owner != null; }

    /** Gives the tile back to the bank (bankruptcy or expired mortgage). */
    public void releaseToBank() {
        if (owner != null) owner.removeOwnedTile(this);
        owner = null;
        mortgaged = false;
        mortgageTurnsLeft = 0;
        removeTrap();
    }

    // ───────────────────────── mortgage ─────────────────────────

    /** Subclasses can block mortgaging (e.g. a street with houses). */
    public boolean canMortgage() {
        return owner != null && !mortgaged;
    }

    public boolean mortgage() {
        if (!canMortgage()) return false;
        owner.receive(getMortgageValue());
        mortgaged = true;
        mortgageTurnsLeft = MORTGAGE_TURN_LIMIT;
        return true;
    }

    public boolean redeem() {
        if (!mortgaged || owner == null) return false;
        if (!owner.spend(getRedeemCost())) return false;
        mortgaged = false;
        mortgageTurnsLeft = 0;
        return true;
    }

    /** Called at the end of the owner's turn. @return true if the mortgage just expired */
    public boolean tickMortgage() {
        if (!mortgaged) return false;
        if (mortgageTurnsLeft > 0) mortgageTurnsLeft--;
        return mortgageTurnsLeft == 0;
    }

    public boolean isMortgaged() { return mortgaged; }

    public int getMortgageTurnsLeft() { return mortgageTurnsLeft; }

    public int getPrice() { return price; }

    public int getMortgageValue() { return price * MORTGAGE_RATE / 100; }

    public int getRedeemCost() { return price * REDEEM_RATE / 100; }
}
