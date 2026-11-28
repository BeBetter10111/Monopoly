package com.monopoly.controller;

import com.monopoly.model.player.Player;

import java.util.List;

/**
 * Keeps track of whose turn it is. Bankrupt players are skipped.
 */
public class TurnManager {
    private final List<Player> players;
    private int currentPlayerIndex;
    private int turnNumber = 1;

    public TurnManager(List<Player> players) {
        if (players.isEmpty()) throw new IllegalArgumentException("A game needs at least one player");
        this.players = List.copyOf(players);
    }

    public Player getCurrentPlayer() {
        return players.get(currentPlayerIndex);
    }

    /** Moves to the next player who is still in the game. */
    public Player advance() {
        for (int i = 0; i < players.size(); i++) {
            currentPlayerIndex = (currentPlayerIndex + 1) % players.size();
            if (!getCurrentPlayer().isBankrupt()) break;
        }
        turnNumber++;
        return getCurrentPlayer();
    }

    public int getTurnNumber() {
        return turnNumber;
    }

    public List<Player> getPlayers() {
        return players;
    }
}
