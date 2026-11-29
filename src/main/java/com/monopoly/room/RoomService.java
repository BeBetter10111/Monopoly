package com.monopoly.room;

import com.monopoly.account.AuthService;
import com.monopoly.account.UserAccount;
import com.monopoly.controller.ActionType;
import com.monopoly.controller.Auction;
import com.monopoly.controller.BotTurnHandler;
import com.monopoly.controller.BotTurnHandler.BotMove;
import com.monopoly.controller.GameCommand;
import com.monopoly.controller.GameConfig;
import com.monopoly.controller.GameController;
import com.monopoly.controller.GameRuleException;
import com.monopoly.model.player.AIPlayer;
import com.monopoly.model.player.HumanPlayer;
import com.monopoly.model.player.Player;
import com.monopoly.controller.TurnPhase;
import com.monopoly.observer.GameEventType;
import com.monopoly.observer.UIObserver;
import com.monopoly.web.dto.ChatRequest;
import com.monopoly.web.dto.CreateRoomRequest;
import com.monopoly.web.dto.JoinResponse;
import com.monopoly.web.dto.JoinRoomRequest;
import com.monopoly.web.dto.RoomView;
import com.monopoly.web.dto.ViewMapper;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Owns every room in memory (one server instance, no database).
 * After each change the full room view is pushed to /topic/rooms/{id}.
 */
@Service
public class RoomService {

    private static final Logger log = LoggerFactory.getLogger(RoomService.class);
    private static final String CODE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final String[] BOT_NAMES = {"Bot Ana", "Bot Bao", "Bot Chi", "Bot Duy"};
    private static final int LOG_SIZE = 60;

    private final Map<String, GameRoom> rooms = new ConcurrentHashMap<>();
    private final SecureRandom random = new SecureRandom();
    private final SimpMessagingTemplate messaging;
    private final AuthService auth;
    private final BotTurnHandler botBrain = new BotTurnHandler();
    private final ScheduledExecutorService botExecutor = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "bot-runner");
        t.setDaemon(true);
        return t;
    });

    private final long botDelayMs;
    private final long auctionSeconds;
    private final long turnSeconds;
    private final long awayTurnSeconds;
    private final long roomTtlMinutes;
    private final int maxRooms;

    public RoomService(SimpMessagingTemplate messaging, AuthService auth,
                       @Value("${monopoly.bot-delay-ms:850}") long botDelayMs,
                       @Value("${monopoly.auction-seconds:20}") long auctionSeconds,
                       @Value("${monopoly.turn-seconds:90}") long turnSeconds,
                       @Value("${monopoly.away-turn-seconds:15}") long awayTurnSeconds,
                       @Value("${monopoly.room-ttl-minutes:120}") long roomTtlMinutes,
                       @Value("${monopoly.max-rooms:200}") int maxRooms) {
        this.messaging = messaging;
        this.auth = auth;
        this.botDelayMs = botDelayMs;
        this.auctionSeconds = auctionSeconds;
        this.turnSeconds = turnSeconds;
        this.awayTurnSeconds = awayTurnSeconds;
        this.roomTtlMinutes = roomTtlMinutes;
        this.maxRooms = maxRooms;
    }

    // ═════════════════════════ lobby ═════════════════════════

    public JoinResponse createRoom(CreateRoomRequest req) {
        return createRoom(req, null);
    }

    /** @param user the logged-in account, or null for a guest */
    public JoinResponse createRoom(CreateRoomRequest req, UserAccount user) {
        if (rooms.size() >= maxRooms) {
            throw new GameRuleException("The server is full right now. Please try again later.");
        }
        String id = newRoomCode();
        GameRoom room = new GameRoom(id, req.roomName().trim(), req.difficulty(), req.humanPlayers(), req.botMode());
        RoomSeat seat = newHumanSeat(req.playerName(), req.tokenIndex(), user);
        room.addSeat(seat);
        room.touch();
        rooms.put(id, room);
        log.info("Room {} created ({} humans, {}, bots {})", id, room.getHumanSeats(), room.getDifficulty(), room.getBotMode());
        return new JoinResponse(id, seat.playerId(), seat.secret(), ViewMapper.toView(room));
    }

    public JoinResponse joinRoom(String roomId, JoinRoomRequest req) {
        return joinRoom(roomId, req, null);
    }

    /**
     * Takes a seat. A logged-in player who already has a seat in this room gets it back
     * (also after the game started), so they can continue on another device.
     */
    public JoinResponse joinRoom(String roomId, JoinRoomRequest req, UserAccount user) {
        GameRoom room = getRoom(roomId);
        RoomSeat seat;
        RoomView view;
        synchronized (room) {
            Optional<RoomSeat> mine = room.findByUser(user == null ? null : user.getId());
            if (mine.isPresent()) {
                return new JoinResponse(room.getId(), mine.get().playerId(), mine.get().secret(), ViewMapper.toView(room));
            }
            if (room.getStatus() != RoomStatus.WAITING) throw new GameRuleException("This game has already started.");
            if (room.isFull()) throw new GameRuleException("This room is full.");
            if (room.isTokenTaken(req.tokenIndex())) throw new GameRuleException("That token is taken - pick another one.");
            seat = newHumanSeat(req.playerName(), req.tokenIndex(), user);
            room.addSeat(seat);
            room.touch();
            view = ViewMapper.toView(room);
        }
        broadcast(room.getId(), view);
        return new JoinResponse(room.getId(), seat.playerId(), seat.secret(), view);
    }

    /** A logged-in player gets back the seat they already have in this room (any status). */
    public JoinResponse rejoin(String roomId, UserAccount user) {
        GameRoom room = getRoom(roomId);
        synchronized (room) {
            RoomSeat seat = room.findByUser(user.getId())
                    .orElseThrow(() -> new ForbiddenActionException("You have no seat in this room."));
            return new JoinResponse(room.getId(), seat.playerId(), seat.secret(), ViewMapper.toView(room));
        }
    }

    public void leaveRoom(String roomId, String secret) {
        GameRoom room = getRoom(roomId);
        RoomView view;
        synchronized (room) {
            RoomSeat seat = requireSeat(room, secret);
            if (room.getStatus() != RoomStatus.WAITING) throw new GameRuleException("You cannot leave a game in progress.");
            if (seat.playerId().equals(room.getHostPlayerId())) {
                rooms.remove(room.getId());
                room.setStatus(RoomStatus.FINISHED);
            } else {
                room.removeSeat(seat.playerId());
            }
            room.touch();
            view = ViewMapper.toView(room);
        }
        broadcast(room.getId(), view);
    }

    public RoomView startGame(String roomId, String secret) {
        GameRoom room = getRoom(roomId);
        RoomView view;
        synchronized (room) {
            RoomSeat seat = requireSeat(room, secret);
            if (!seat.playerId().equals(room.getHostPlayerId())) throw new ForbiddenActionException("Only the host can start the game.");
            if (room.getStatus() != RoomStatus.WAITING) throw new GameRuleException("The game has already started.");

            int bots = room.botSeatsToAdd();
            if (room.getSeats().size() + bots < 2) {
                throw new GameRuleException("You need at least 2 players. Wait for a friend or enable bots.");
            }
            for (int i = 0; i < bots; i++) {
                room.addSeat(new RoomSeat(newId(), "", BOT_NAMES[i % BOT_NAMES.length], freeToken(room), true, null));
            }

            GameConfig config = GameConfig.forDifficulty(room.getDifficulty());
            List<Player> players = new ArrayList<>();
            for (RoomSeat s : room.getSeats()) {
                players.add(s.bot()
                        ? new AIPlayer(s.playerId(), s.name(), config.initialCapital(), s.tokenIndex(), room.getBotMode().createStrategy())
                        : new HumanPlayer(s.playerId(), s.name(), config.initialCapital(), s.tokenIndex()));
            }
            GameController game = new GameController(config, players);
            UIObserver uiLog = new UIObserver(LOG_SIZE);
            game.addObserver(uiLog);
            room.attachGame(game, uiLog);
            room.setStatus(RoomStatus.PLAYING);
            game.start();
            room.touch();
            startTurnTimer(room, game);
            view = ViewMapper.toView(room);
        }
        broadcast(room.getId(), view);
        scheduleBotIfNeeded(room);
        return view;
    }

    // ═════════════════════════ chat ═════════════════════════

    private static final long CHAT_MIN_INTERVAL_MS = 700;

    /** Any seated player (also in the waiting room) can chat. Spectators cannot. */
    public RoomView chat(String roomId, String secret, String rawText) {
        GameRoom room = getRoom(roomId);
        RoomView view;
        synchronized (room) {
            RoomSeat seat = requireSeat(room, secret);
            String text = rawText == null ? "" : rawText.replaceAll("\\s+", " ").trim();
            if (text.isEmpty()) throw new GameRuleException("Type a message first.");
            if (text.length() > ChatRequest.MAX_LENGTH) text = text.substring(0, ChatRequest.MAX_LENGTH);
            long now = System.currentTimeMillis();
            if (now - room.getLastChatAt(seat.playerId()) < CHAT_MIN_INTERVAL_MS) {
                throw new GameRuleException("Slow down a little!");
            }
            room.addChat(seat, text, now);
            room.touch(); // new version for clients; the turn timer is not affected
            view = ViewMapper.toView(room);
        }
        broadcast(room.getId(), view);
        return view;
    }

    // ═════════════════════════ game ═════════════════════════

    public RoomView act(String roomId, String secret, GameCommand command) {
        GameRoom room = getRoom(roomId);
        RoomView view;
        synchronized (room) {
            RoomSeat seat = requireSeat(room, secret);
            GameController game = room.getGame();
            if (game == null) throw new GameRuleException("The game has not started yet.");
            game.handle(seat.playerId(), command);
            room.markActive(seat.playerId());
            afterChange(room);
            view = ViewMapper.toView(room);
        }
        broadcast(room.getId(), view);
        scheduleBotIfNeeded(room);
        return view;
    }

    public RoomView view(String roomId) {
        GameRoom room = getRoom(roomId);
        synchronized (room) {
            return ViewMapper.toView(room);
        }
    }

    private void afterChange(GameRoom room) {
        GameController game = room.getGame();
        if (game != null && game.isGameOver()) {
            room.setStatus(RoomStatus.FINISHED);
            recordStatsIfFinished(room, game);
        }
        if (game != null) startAuctionTimerIfNeeded(room, game);
        room.touch();
        if (game != null) startTurnTimer(room, game);
    }

    // ═════════════════════════ idle players ═════════════════════════

    /**
     * Restarts the turn clock after every change. If the human whose turn it is does nothing until it runs out,
     * the server plays the rest of their turn for them (cautiously). Two idle turns in a row mark them "away",
     * which shortens their clock until they act again.
     */
    private void startTurnTimer(GameRoom room, GameController game) {
        Player current = game.getCurrentPlayer();
        if (game.isGameOver() || current.isBot() || game.getPhase() == TurnPhase.AUCTION) {
            room.setTurnTimer(0, null);
            return;
        }
        long seconds = room.isAway(current.getId()) ? awayTurnSeconds : turnSeconds;
        long token = room.nextTurnTimerToken();
        room.setTurnTimer(token, Instant.now().plusSeconds(seconds));
        botExecutor.schedule(() -> autoPlayIdleTurn(room, token), seconds, TimeUnit.SECONDS);
    }

    private void autoPlayIdleTurn(GameRoom room, long token) {
        RoomView view = null;
        try {
            synchronized (room) {
                GameController game = room.getGame();
                if (game == null || game.isGameOver() || room.getTurnTimerToken() != token) return;
                Player idle = game.getCurrentPlayer();
                if (idle.isBot()) return;

                boolean nowAway = room.recordIdleTurn(idle.getId());
                game.getContext().log(GameEventType.INFO, idle, idle.getName() + " ran out of time - the server plays this turn."
                        + (nowAway ? " " + idle.getName() + " is marked away." : ""));
                for (int step = 0; step < 40; step++) {
                    if (game.isGameOver() || game.getPhase() == TurnPhase.AUCTION || game.getCurrentPlayer() != idle) break;
                    GameCommand command = botBrain.nextCommand(game, idle);
                    boolean ok = tryHandle(game, idle, command)
                            || tryHandle(game, idle, GameCommand.of(ActionType.DECLINE_BUY))
                            || tryHandle(game, idle, GameCommand.of(ActionType.END_TURN))
                            || tryHandle(game, idle, GameCommand.of(ActionType.ROLL));
                    if (!ok) break;
                }
                afterChange(room);
                view = ViewMapper.toView(room);
            }
            broadcast(room.getId(), view);
        } catch (RuntimeException e) {
            log.error("Auto-play failed in room {}", room.getId(), e);
        } finally {
            scheduleBotIfNeeded(room);
        }
    }

    /** Players who do not bid in time are treated as passing, so one absent player cannot block the table. */
    private void startAuctionTimerIfNeeded(GameRoom room, GameController game) {
        Auction auction = game.getAuction();
        if (auction == null || room.getTimedAuctionId() == auction.getId()) return;
        long auctionId = auction.getId();
        room.setAuctionTimer(auctionId, Instant.now().plusSeconds(auctionSeconds));
        botExecutor.schedule(() -> closeAuctionOnTimeout(room, auctionId), auctionSeconds, TimeUnit.SECONDS);
    }

    private void closeAuctionOnTimeout(GameRoom room, long auctionId) {
        RoomView view = null;
        try {
            synchronized (room) {
                GameController game = room.getGame();
                if (game != null && game.forceCloseAuction(auctionId)) {
                    afterChange(room);
                    view = ViewMapper.toView(room);
                }
            }
            broadcast(room.getId(), view);
        } catch (RuntimeException e) {
            log.error("Closing auction failed in room {}", room.getId(), e);
        } finally {
            scheduleBotIfNeeded(room);
        }
    }

    // ═════════════════════════ bots ═════════════════════════

    private void scheduleBotIfNeeded(GameRoom room) {
        synchronized (room) {
            GameController game = room.getGame();
            if (game == null || game.isGameOver() || room.isBotStepScheduled()) return;
            Optional<BotMove> move = botBrain.nextBotMove(game);
            if (move.isEmpty()) return;
            room.setBotStepScheduled(true);
            boolean humansLeft = game.getPlayers().stream().anyMatch(p -> !p.isBot() && !p.isBankrupt());
            boolean quickAnswer = move.get().bot() != game.getCurrentPlayer(); // bids and trade answers
            long delay = !humansLeft ? Math.min(150, botDelayMs) : quickAnswer ? botDelayMs / 2 : botDelayMs;
            botExecutor.schedule(() -> runBotStep(room), delay, TimeUnit.MILLISECONDS);
        }
    }

    private void runBotStep(GameRoom room) {
        RoomView view = null;
        try {
            synchronized (room) {
                room.setBotStepScheduled(false);
                GameController game = room.getGame();
                if (!rooms.containsKey(room.getId()) || game == null || game.isGameOver()) return;
                Optional<BotMove> move = botBrain.nextBotMove(game);
                if (move.isEmpty()) return;
                Player bot = move.get().bot();

                if (!tryHandle(game, bot, move.get().command())) {
                    // Should not happen, but never let a bot freeze the table.
                    boolean recovered = tryHandle(game, bot, GameCommand.bid(0))
                            || tryHandle(game, bot, GameCommand.of(ActionType.REJECT_TRADE))
                            || tryHandle(game, bot, GameCommand.of(ActionType.DECLINE_BUY))
                            || tryHandle(game, bot, GameCommand.of(ActionType.ROLL))
                            || tryHandle(game, bot, GameCommand.of(ActionType.END_TURN))
                            || tryHandle(game, bot, GameCommand.of(ActionType.DECLARE_BANKRUPTCY));
                    if (!recovered) log.error("Bot {} is stuck in room {}", bot.getName(), room.getId());
                }
                afterChange(room);
                view = ViewMapper.toView(room);
            }
            broadcast(room.getId(), view);
        } catch (RuntimeException e) {
            log.error("Bot step failed in room {}", room.getId(), e);
        } finally {
            scheduleBotIfNeeded(room);
        }
    }

    private boolean tryHandle(GameController game, Player bot, GameCommand command) {
        if (command == null) return false;
        try {
            game.handle(bot.getId(), command);
            return true;
        } catch (GameRuleException e) {
            log.debug("Bot {} could not {}: {}", bot.getName(), command.type(), e.getMessage());
            return false;
        }
    }

    // ═════════════════════════ housekeeping ═════════════════════════

    @Scheduled(fixedDelay = 10 * 60 * 1000L, initialDelay = 10 * 60 * 1000L)
    public void removeIdleRooms() {
        Instant cutoff = Instant.now().minus(Duration.ofMinutes(roomTtlMinutes));
        rooms.values().removeIf(r -> r.getLastActivity().isBefore(cutoff));
    }

    @PreDestroy
    public void shutdown() {
        botExecutor.shutdownNow();
    }

    public int roomCount() {
        return rooms.size();
    }

    // ═════════════════════════ helpers ═════════════════════════

    private GameRoom getRoom(String roomId) {
        GameRoom room = roomId == null ? null : rooms.get(roomId.trim().toUpperCase());
        if (room == null) throw new RoomNotFoundException(roomId);
        return room;
    }

    private RoomSeat requireSeat(GameRoom room, String secret) {
        return room.findBySecret(secret)
                .orElseThrow(() -> new ForbiddenActionException("You are not a player in this room."));
    }

    private RoomSeat newHumanSeat(String name, int tokenIndex, UserAccount user) {
        return new RoomSeat(newId(), UUID.randomUUID().toString(), name.trim(), tokenIndex, false,
                user == null ? null : user.getId());
    }

    /** Adds the finished game to the statistics of every registered player at the table (once). */
    private void recordStatsIfFinished(GameRoom room, GameController game) {
        if (!game.isGameOver() || !room.markStatsRecorded()) return;
        List<Long> userIds = room.getSeats().stream().map(RoomSeat::userId).filter(java.util.Objects::nonNull).toList();
        if (userIds.isEmpty()) return;
        Player winner = game.getWinner();
        Long winnerUser = winner == null ? null : room.getSeats().stream()
                .filter(s -> s.playerId().equals(winner.getId())).map(RoomSeat::userId).findFirst().orElse(null);
        try {
            auth.recordGame(userIds, winnerUser);
        } catch (RuntimeException e) {
            log.warn("Could not save game statistics for room {}", room.getId(), e);
        }
    }

    private int freeToken(GameRoom room) {
        for (int i = 0; i < GameRoom.TOKEN_COUNT; i++) {
            if (!room.isTokenTaken(i)) return i;
        }
        return 0;
    }

    private String newId() {
        return UUID.randomUUID().toString().substring(0, 8);
    }

    private String newRoomCode() {
        for (int attempt = 0; attempt < 20; attempt++) {
            StringBuilder sb = new StringBuilder(6);
            for (int i = 0; i < 6; i++) sb.append(CODE_CHARS.charAt(random.nextInt(CODE_CHARS.length())));
            String code = sb.toString();
            if (!rooms.containsKey(code)) return code;
        }
        throw new IllegalStateException("Could not generate a room code");
    }

    private void broadcast(String roomId, RoomView view) {
        if (view != null) messaging.convertAndSend("/topic/rooms/" + roomId, view);
    }
}
