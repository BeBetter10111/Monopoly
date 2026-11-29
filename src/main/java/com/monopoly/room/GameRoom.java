package com.monopoly.room;

import com.monopoly.controller.GameController;
import com.monopoly.model.GameDifficulty;
import com.monopoly.observer.UIObserver;

import java.time.Instant;
import java.util.ArrayList;
import java.util.ArrayDeque;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.List;
import java.util.Optional;

/**
 * A lobby room. While WAITING people take seats; when the host starts, empty seats are filled with
 * bots and a {@link GameController} is created. All access is synchronized on the room instance.
 */
public class GameRoom {

    public static final int MAX_PLAYERS = 4;
    public static final int TOKEN_COUNT = 5;
    public static final int AWAY_AFTER_IDLE_TURNS = 2;
    public static final int CHAT_HISTORY = 50;

    private final String id;
    private final String name;
    private final GameDifficulty difficulty;
    private final int humanSeats;
    private final BotMode botMode;
    private final List<RoomSeat> seats = new ArrayList<>();

    private String hostPlayerId;
    private RoomStatus status = RoomStatus.WAITING;
    private GameController game;
    private UIObserver log;
    private Instant lastActivity = Instant.now();
    private long version;
    private boolean botStepScheduled;
    private boolean statsRecorded;
    private final Deque<ChatMessage> chat = new ArrayDeque<>();
    private final Map<String, Long> lastChatAt = new HashMap<>();
    private long chatSeq;
    private long turnTimerToken;
    private long turnTimerSeq;
    private Instant turnDeadline;
    private final Map<String, Integer> idleTurns = new HashMap<>();
    private long timedAuctionId;
    private Instant auctionDeadline;

    public GameRoom(String id, String name, GameDifficulty difficulty, int humanSeats, BotMode botMode) {
        this.id = id;
        this.name = name;
        this.difficulty = difficulty;
        this.humanSeats = Math.max(1, Math.min(MAX_PLAYERS, humanSeats));
        this.botMode = this.humanSeats == MAX_PLAYERS ? BotMode.NONE : botMode;
    }

    public boolean isFull() {
        return seats.size() >= humanSeats;
    }

    public boolean isTokenTaken(int tokenIndex) {
        return seats.stream().anyMatch(s -> s.tokenIndex() == tokenIndex);
    }

    public void addSeat(RoomSeat seat) {
        seats.add(seat);
        if (hostPlayerId == null) hostPlayerId = seat.playerId();
    }

    public void removeSeat(String playerId) {
        seats.removeIf(s -> s.playerId().equals(playerId));
    }

    public Optional<RoomSeat> findByUser(Long userId) {
        if (userId == null) return Optional.empty();
        return seats.stream().filter(s -> userId.equals(s.userId())).findFirst();
    }

    /** @return true the first time it is called (statistics are recorded once per game) */
    public boolean markStatsRecorded() {
        if (statsRecorded) return false;
        statsRecorded = true;
        return true;
    }

    public Optional<RoomSeat> findBySecret(String secret) {
        if (secret == null || secret.isBlank()) return Optional.empty();
        return seats.stream().filter(s -> !s.bot() && s.secret().equals(secret)).findFirst();
    }

    public int botSeatsToAdd() {
        if (botMode == BotMode.NONE) return 0;
        return MAX_PLAYERS - seats.size();
    }

    public void touch() {
        lastActivity = Instant.now();
        version++;
    }

    // ── getters / setters ──

    public String getId() { return id; }
    public String getName() { return name; }
    public GameDifficulty getDifficulty() { return difficulty; }
    public int getHumanSeats() { return humanSeats; }
    public BotMode getBotMode() { return botMode; }
    public List<RoomSeat> getSeats() { return Collections.unmodifiableList(seats); }
    public String getHostPlayerId() { return hostPlayerId; }
    public RoomStatus getStatus() { return status; }
    public void setStatus(RoomStatus status) { this.status = status; }
    public GameController getGame() { return game; }
    public UIObserver getLog() { return log; }
    public Instant getLastActivity() { return lastActivity; }
    public long getVersion() { return version; }
    public boolean isBotStepScheduled() { return botStepScheduled; }
    public void setBotStepScheduled(boolean botStepScheduled) { this.botStepScheduled = botStepScheduled; }

    // ── chat ──

    public List<ChatMessage> getChat() { return List.copyOf(chat); }

    public long getLastChatAt(String playerId) { return lastChatAt.getOrDefault(playerId, 0L); }

    public void addChat(RoomSeat seat, String text, long now) {
        chat.addLast(new ChatMessage(++chatSeq, seat.playerId(), seat.name(), text, now));
        while (chat.size() > CHAT_HISTORY) chat.removeFirst();
        lastChatAt.put(seat.playerId(), now);
    }

    public long getTurnTimerToken() { return turnTimerToken; }

    /** Each game change starts a new turn timer; older timers see a different token and do nothing. */
    public long nextTurnTimerToken() { return ++turnTimerSeq; }
    public Instant getTurnDeadline() { return turnDeadline; }

    public void setTurnTimer(long token, Instant deadline) {
        this.turnTimerToken = token;
        this.turnDeadline = deadline;
    }

    /** Counts an auto-played turn. @return true if the player has just become "away" */
    public boolean recordIdleTurn(String playerId) {
        int count = idleTurns.merge(playerId, 1, Integer::sum);
        return count == AWAY_AFTER_IDLE_TURNS;
    }

    public void markActive(String playerId) {
        idleTurns.remove(playerId);
    }

    public boolean isAway(String playerId) {
        return idleTurns.getOrDefault(playerId, 0) >= AWAY_AFTER_IDLE_TURNS;
    }

    public Set<String> getAwayPlayerIds() {
        return idleTurns.entrySet().stream()
                .filter(e -> e.getValue() >= AWAY_AFTER_IDLE_TURNS)
                .map(Map.Entry::getKey)
                .collect(Collectors.toSet());
    }

    public long getTimedAuctionId() { return timedAuctionId; }
    public Instant getAuctionDeadline() { return auctionDeadline; }

    public void setAuctionTimer(long auctionId, Instant deadline) {
        this.timedAuctionId = auctionId;
        this.auctionDeadline = deadline;
    }

    public void attachGame(GameController game, UIObserver log) {
        this.game = game;
        this.log = log;
    }
}
