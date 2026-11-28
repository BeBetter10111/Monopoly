package com.monopoly.model.tile;

import com.monopoly.context.GameContext;
import com.monopoly.model.player.Player;

/**
 * A street that belongs to a colour group and can hold houses / a hotel.
 * houses: 0..4 = number of houses, 5 = hotel.
 */
public class PropertyTile extends OwnableTile {

    public static final int MAX_HOUSES = 4;
    public static final int HOTEL_MARKER = 5;

    private final int[] rentTiers;   // [base, 1 house, 2, 3, 4, hotel]
    private final String colorGroup;
    private final int groupSize;
    private final int houseCost;

    private int houses;

    public PropertyTile(int position, String name, int price, int[] rentTiers,
                        String colorGroup, int groupSize, int houseCost) {
        super(position, name, price);
        if (rentTiers.length != 6) {
            throw new IllegalArgumentException("rentTiers needs 6 values: base, 1-4 houses, hotel");
        }
        this.rentTiers = rentTiers.clone();
        this.colorGroup = colorGroup;
        this.groupSize = groupSize;
        this.houseCost = houseCost;
    }

    @Override
    public int calcRent(Player lander, GameContext context) {
        if (houses == 0) {
            // đủ bộ màu mà chưa xây nhà thì tiền thuê gấp đôi
            return hasMonopoly() ? rentTiers[0] * 2 : rentTiers[0];
        }
        return rentTiers[Math.min(houses, HOTEL_MARKER)];
    }

    /** True when the owner holds every street of this colour and none is mortgaged. */
    public boolean hasMonopoly() {
        Player owner = getOwner();
        if (owner == null) return false;
        long owned = owner.getProperties().stream()
                .filter(p -> p.getColorGroup().equals(colorGroup) && !p.isMortgaged())
                .count();
        return owned == groupSize;
    }

    public boolean canBuildHouse() {
        return getOwner() != null && !isMortgaged() && hasMonopoly() && houses < HOTEL_MARKER;
    }

    public boolean buildHouse(GameContext context) {
        if (!canBuildHouse()) return false;
        boolean supplyLeft = houses < MAX_HOUSES
                ? context.getBank().getHousePool() > 0
                : context.getBank().getHotelPool() > 0;
        if (!supplyLeft) return false;
        if (!getOwner().spend(houseCost)) return false;

        if (houses < MAX_HOUSES) {
            context.getBank().useHouse();
        } else {
            context.getBank().returnHouses(MAX_HOUSES);
            context.getBank().useHotel();
        }
        houses++;
        return true;
    }

    /** Sells one level back to the bank for half the build cost. */
    public boolean sellHouse(GameContext context) {
        if (houses == 0 || getOwner() == null) return false;
        if (houses == HOTEL_MARKER) {
            context.getBank().returnHotel();
            context.getBank().useHouses(MAX_HOUSES);
        } else {
            context.getBank().returnHouse();
        }
        houses--;
        getOwner().receive(houseCost / 2);
        return true;
    }

    /** Removes one level without paying anything (used by the "downgrade" card). */
    public boolean downgrade() {
        if (houses == 0) return false;
        houses--;
        return true;
    }

    @Override
    public boolean canMortgage() {
        return super.canMortgage() && houses == 0;
    }

    @Override
    public void releaseToBank() {
        houses = 0;
        super.releaseToBank();
    }

    public int[] getRentTiers() { return rentTiers.clone(); }
    public String getColorGroup() { return colorGroup; }
    public int getGroupSize() { return groupSize; }
    public long getTotalInColorGroup() { return groupSize; }
    public int getHouseCost() { return houseCost; }
    public int getHouses() { return houses; }
    public boolean hasHotel() { return houses == HOTEL_MARKER; }
}
