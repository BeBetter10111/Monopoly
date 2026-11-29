package com.monopoly.web.dto;

import com.monopoly.context.GameContext;
import com.monopoly.controller.Auction;
import com.monopoly.controller.TradeOffer;
import com.monopoly.controller.GameConfig;
import com.monopoly.controller.GameController;
import com.monopoly.controller.PendingDecision;
import com.monopoly.model.player.Player;
import com.monopoly.model.tile.ChanceTile;
import com.monopoly.model.tile.CommunityChestTile;
import com.monopoly.model.tile.FreeParkingTile;
import com.monopoly.model.tile.GoTile;
import com.monopoly.model.tile.GoToJailTile;
import com.monopoly.model.tile.JailTile;
import com.monopoly.model.tile.OwnableTile;
import com.monopoly.model.tile.PropertyTile;
import com.monopoly.model.tile.RailroadTile;
import com.monopoly.model.tile.TaxTile;
import com.monopoly.model.tile.Tile;
import com.monopoly.model.tile.UtilityTile;
import com.monopoly.room.GameRoom;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Turns the domain objects into plain JSON-friendly records. Secrets never leave the server.
 */
public final class ViewMapper {

    private ViewMapper() {}

    public static RoomView toView(GameRoom room) {
        List<RoomView.SeatView> seats = room.getSeats().stream()
                .map(s -> new RoomView.SeatView(s.playerId(), s.name(), s.tokenIndex(), s.bot(),
                        s.playerId().equals(room.getHostPlayerId()), s.userId() != null))
                .toList();
        GameConfig cfg = GameConfig.forDifficulty(room.getDifficulty());
        GameView game = room.getGame() == null ? null : toView(room, room.getGame());
        return new RoomView(room.getId(), room.getName(), room.getDifficulty().name(), room.getStatus().name(),
                room.getHumanSeats(), room.getBotMode().name(), cfg.initialCapital(), room.getHostPlayerId(),
                room.getVersion(), seats, game,
                room.getChat().stream()
                        .map(c -> new RoomView.ChatView(c.seq(), c.playerId(), c.name(), c.text(), c.at()))
                        .toList());
    }

    private static GameView toView(GameRoom room, GameController game) {
        GameContext ctx = game.getContext();
        List<Player> players = game.getPlayers();

        List<GameView.PlayerView> playerViews = new ArrayList<>();
        for (int i = 0; i < players.size(); i++) {
            Player p = players.get(i);
            playerViews.add(new GameView.PlayerView(p.getId(), p.getName(), p.getTokenIndex(), i, p.isBot(),
                    p.getBalance(), p.getNetWorth(), p.getPosition(), p.isInJail(), p.getJailTurns(),
                    p.getFrozenTurns(), p.getJailFreeCards(), p.getHardModeSwapCards(), p.isBankrupt(),
                    p.getDebtTurnsRemaining()));
        }

        List<GameView.TileView> tiles = ctx.getBoard().getTiles().stream().map(t -> toView(t, ctx)).toList();

        PendingDecision pd = game.getPendingDecision();
        GameView.PendingView pending = null;
        if (pd != null) {
            List<String> targetIds = List.of();
            if (pd.card() != null) {
                Player chooser = ctx.findPlayer(pd.playerId()).orElse(null);
                targetIds = chooser == null ? List.of()
                        : pd.card().validTargets(chooser, ctx).stream().map(Player::getId).toList();
            }
            pending = new GameView.PendingView(pd.type().name(), pd.playerId(), pd.tileIndex(), pd.price(), pd.message(),
                    pd.card() == null ? null : pd.card().getEffect().name(), targetIds);
        }

        List<GameView.EventView> log = room.getLog().getRecentEvents().stream()
                .map(e -> new GameView.EventView(e.seq(), e.type().name(), e.playerId(), e.message()))
                .toList();

        GameConfig cfg = game.getConfig();
        GameView.RulesView rules = new GameView.RulesView(cfg.difficulty().name(), cfg.bailAmount(), cfg.maxJailTurns(),
                cfg.trapCost(), cfg.debtGraceTurns(), cfg.maxTurns(), OwnableTile.MORTGAGE_TURN_LIMIT);

        Auction a = game.getAuction();
        GameView.AuctionView auction = null;
        if (a != null) {
            long msLeft = room.getAuctionDeadline() == null || room.getTimedAuctionId() != a.getId() ? 0
                    : Math.max(0, Duration.between(Instant.now(), room.getAuctionDeadline()).toMillis());
            auction = new GameView.AuctionView(a.getId(), a.getTileIndex(), a.getParticipants(),
                    List.copyOf(a.getBids().keySet()), msLeft);
        }

        TradeOffer t = game.getOpenTrade();
        GameView.TradeView trade = t == null ? null : new GameView.TradeView(t.id(), t.fromId(), t.toId(),
                t.giveTiles(), t.giveCash(), t.getTiles(), t.getCash());

        Player winner = game.getWinner();
        return new GameView(game.getPhase().name(), game.getCurrentPlayer().getId(), game.canRollAgain(),
                game.getLastRoll(), game.getTurnNumber(), winner == null ? null : winner.getId(),
                pending, auction, trade, turnMsLeft(room), List.copyOf(room.getAwayPlayerIds()),
                playerViews, tiles, log, rules);
    }

    /** Time left for the current human player before the server plays their turn (null when not timed). */
    private static Long turnMsLeft(GameRoom room) {
        if (room.getTurnDeadline() == null) return null;
        return Math.max(0, Duration.between(Instant.now(), room.getTurnDeadline()).toMillis());
    }

    private static GameView.TileView toView(Tile tile, GameContext ctx) {
        GameView.TrapView trap = tile.hasTrap()
                ? new GameView.TrapView(tile.getTrap().getType().name(), tile.getTrap().getOwner().getId())
                : null;

        if (tile instanceof OwnableTile o) {
            String ownerId = o.getOwner() == null ? null : o.getOwner().getId();
            Integer rent = null;
            if (o.getOwner() != null && !o.isMortgaged() && !(o instanceof UtilityTile)) {
                rent = o.calcRent(null, ctx);
            }
            if (o instanceof PropertyTile p) {
                return new GameView.TileView(tile.getPosition(), tile.getName(), "PROPERTY", p.getPrice(),
                        p.getColorGroup(), ownerId, p.getHouses(), p.isMortgaged(), p.getMortgageTurnsLeft(),
                        rent, p.getRentTiers(), p.getHouseCost(), null, p.getMortgageValue(), p.getRedeemCost(), trap);
            }
            String type = o instanceof RailroadTile ? "RAILROAD" : "UTILITY";
            return new GameView.TileView(tile.getPosition(), tile.getName(), type, o.getPrice(), null, ownerId, 0,
                    o.isMortgaged(), o.getMortgageTurnsLeft(), rent, null, null, null,
                    o.getMortgageValue(), o.getRedeemCost(), trap);
        }

        String type;
        Integer tax = null;
        if (tile instanceof GoTile) type = "GO";
        else if (tile instanceof JailTile) type = "JAIL";
        else if (tile instanceof FreeParkingTile) type = "FREE_PARKING";
        else if (tile instanceof GoToJailTile) type = "GO_TO_JAIL";
        else if (tile instanceof ChanceTile) type = "CHANCE";
        else if (tile instanceof CommunityChestTile) type = "COMMUNITY_CHEST";
        else if (tile instanceof TaxTile t) {
            type = "TAX";
            tax = t.getTaxAmount();
        } else type = "OTHER";

        return new GameView.TileView(tile.getPosition(), tile.getName(), type, null, null, null, 0, false, 0,
                null, null, null, tax, null, null, trap);
    }
}
