package com.monopoly.model.finance;

import com.monopoly.model.player.Player;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * The bank: pays salaries and card rewards, collects taxes, and holds the house / hotel supply.
 * It also remembers the last dice total (needed for utility rent) and a short transaction history.
 */
public class Bank {

    public static final String NAME = "Bank";
    private static final int HISTORY_SIZE = 200;

    private int housePool;
    private int hotelPool;
    private int lastDiceTotal = 2;
    private final Deque<Transaction> history = new ArrayDeque<>();

    public Bank(int houseCount, int hotelCount) {
        this.housePool = houseCount;
        this.hotelPool = hotelCount;
    }

    /** Classic supply: 32 houses, 12 hotels. */
    public Bank() {
        this(32, 12);
    }

    public int getLastDiceTotal() { return lastDiceTotal; }

    public void setLastDiceTotal(int lastDiceTotal) {
        this.lastDiceTotal = Math.max(2, lastDiceTotal);
    }

    /** The bank never runs out of money. */
    public void pay(Player player, int amount) {
        if (player == null || amount <= 0) return;
        player.receive(amount);
        record(NAME, player.getName(), amount, "bank payment");
    }

    public void collect(Player player, int amount, String reason) {
        record(player == null ? "?" : player.getName(), NAME, amount, reason);
    }

    public void record(String from, String to, int amount, String reason) {
        history.addLast(new Transaction(from, to, amount, reason));
        while (history.size() > HISTORY_SIZE) history.removeFirst();
    }

    public List<Transaction> getHistory() {
        return new ArrayList<>(history);
    }

    // ── buildings supply ──

    public int getHousePool() { return housePool; }
    public int getHotelPool() { return hotelPool; }

    public void useHouse() { if (housePool > 0) housePool--; }

    public void useHouses(int count) {
        for (int i = 0; i < count; i++) useHouse();
    }

    public void returnHouse() { housePool++; }

    public void returnHouses(int count) { housePool += Math.max(0, count); }

    public void useHotel() { if (hotelPool > 0) hotelPool--; }

    public void returnHotel() { hotelPool++; }
}
