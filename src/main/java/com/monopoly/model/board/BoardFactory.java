package com.monopoly.model.board;

import com.monopoly.model.card.CardDeck;
import com.monopoly.model.tile.ChanceTile;
import com.monopoly.model.tile.CommunityChestTile;
import com.monopoly.model.tile.FreeParkingTile;
import com.monopoly.model.tile.GoTile;
import com.monopoly.model.tile.GoToJailTile;
import com.monopoly.model.tile.JailTile;
import com.monopoly.model.tile.PropertyTile;
import com.monopoly.model.tile.RailroadTile;
import com.monopoly.model.tile.TaxTile;
import com.monopoly.model.tile.Tile;
import com.monopoly.model.tile.UtilityTile;

import java.util.ArrayList;
import java.util.List;

/**
 * Factory pattern: builds the 40-tile board exactly as drawn in BoardGame.png
 * (GO bottom-right, moving clockwise: bottom row → left column → top row → right column).
 */
public final class BoardFactory {

    public static final String BROWN = "Brown";
    public static final String LIGHT_BLUE = "LightBlue";
    public static final String PURPLE = "Purple";
    public static final String ORANGE = "Orange";
    public static final String RED = "Red";
    public static final String YELLOW = "Yellow";
    public static final String GREEN = "Green";
    public static final String DARK_BLUE = "DarkBlue";

    private BoardFactory() {}

    public static Board createStandardBoard(CardDeck chanceDeck, CardDeck communityDeck) {
        List<Tile> t = new ArrayList<>(40);

        // ── bottom row (house cost $50) ──
        t.add(new GoTile(0));
        t.add(street(1, "Vienna", 40, BROWN, 2, 50));
        t.add(new CommunityChestTile(2, communityDeck));
        t.add(street(3, "Phnom Penh", 60, BROWN, 2, 50));
        t.add(new TaxTile(4, "Income Tax", 100));
        t.add(new RailroadTile(5, "Hanoi Station"));
        t.add(street(6, "Bangkok", 100, LIGHT_BLUE, 3, 50));
        t.add(new ChanceTile(7, chanceDeck));
        t.add(street(8, "Kuala Lumpur", 100, LIGHT_BLUE, 3, 50));
        t.add(street(9, "Singapore", 115, LIGHT_BLUE, 3, 50));

        // ── left column (house cost $100) ──
        t.add(new JailTile(10));
        t.add(street(11, "New Delhi", 230, PURPLE, 3, 100));
        t.add(new UtilityTile(12, "Electric Co."));
        t.add(street(13, "Bhutan", 240, PURPLE, 3, 100));
        t.add(street(14, "Nepal", 230, PURPLE, 3, 100));
        t.add(new CommunityChestTile(15, communityDeck));
        t.add(street(16, "Beijing", 180, ORANGE, 3, 100));
        t.add(new RailroadTile(17, "Sai Gon Station"));
        t.add(street(18, "Seoul", 185, ORANGE, 3, 100));
        t.add(street(19, "Tokyo", 195, ORANGE, 3, 100));

        // ── top row (house cost $150) ──
        t.add(new FreeParkingTile(20, "Airport"));
        t.add(street(21, "Istanbul", 150, RED, 3, 150));
        t.add(new ChanceTile(22, chanceDeck));
        t.add(street(23, "Athens", 160, RED, 3, 150));
        t.add(street(24, "Roma", 150, RED, 3, 150));
        t.add(new RailroadTile(25, "Da Nang Station"));
        t.add(street(26, "Madrid", 270, YELLOW, 3, 150));
        t.add(street(27, "Lisbon", 280, YELLOW, 3, 150));
        t.add(new UtilityTile(28, "Water Works"));
        t.add(street(29, "Paris", 270, YELLOW, 3, 150));

        // ── right column (house cost $200) ──
        t.add(new GoToJailTile(30));
        t.add(street(31, "Moskova", 300, GREEN, 3, 200));
        t.add(street(32, "Berlin", 300, GREEN, 3, 200));
        t.add(new CommunityChestTile(33, communityDeck));
        t.add(street(34, "Zürich", 320, GREEN, 3, 200));
        t.add(new RailroadTile(35, "Hue Station"));
        t.add(new ChanceTile(36, chanceDeck));
        t.add(street(37, "London", 350, DARK_BLUE, 2, 200));
        t.add(new TaxTile(38, "Income Tax", 100));
        t.add(street(39, "New York", 400, DARK_BLUE, 2, 200));

        return new Board(t);
    }

    private static PropertyTile street(int pos, String name, int price, String group, int groupSize, int houseCost) {
        return new PropertyTile(pos, name, price, rentTiersFor(price), group, groupSize, houseCost);
    }

    /**
     * Rent table derived from the price, close to classic Monopoly ratios
     * (price 400 → 40 / 200 / 560 / 1280 / 1600 / 2000).
     */
    static int[] rentTiersFor(int price) {
        int base = Math.max(2, price / 10);
        return new int[]{
                base,
                roundTo5(price * 0.5),
                roundTo5(price * 1.4),
                roundTo5(price * 3.2),
                roundTo5(price * 4.0),
                roundTo5(price * 5.0)
        };
    }

    private static int roundTo5(double value) {
        return (int) (Math.round(value / 5.0) * 5);
    }
}
