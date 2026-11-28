package com.monopoly.controller;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * A sealed-bid auction for a tile nobody bought. Every participant bids once (0 = pass);
 * the highest bid wins, ties go to the player who comes first in turn order from the current player.
 */
public class Auction {

    private final long id;
    private final int tileIndex;
    private final List<String> participants;          // turn order, starting with the current player
    private final Map<String, Integer> bids = new LinkedHashMap<>();

    public Auction(long id, int tileIndex, List<String> participants) {
        this.id = id;
        this.tileIndex = tileIndex;
        this.participants = List.copyOf(participants);
    }

    public boolean isParticipant(String playerId) {
        return participants.contains(playerId);
    }

    public boolean hasBid(String playerId) {
        return bids.containsKey(playerId);
    }

    void placeBid(String playerId, int amount) {
        bids.put(playerId, Math.max(0, amount));
    }

    void removeParticipantBid(String playerId) {
        bids.put(playerId, 0);
    }

    public boolean isComplete() {
        return participants.stream().allMatch(bids::containsKey);
    }

    public long getId() { return id; }
    public int getTileIndex() { return tileIndex; }
    public List<String> getParticipants() { return participants; }
    public Map<String, Integer> getBids() { return Collections.unmodifiableMap(bids); }
}
