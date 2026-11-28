package com.monopoly.controller;

import com.monopoly.interfaces.IBuyStrategy;
import com.monopoly.interfaces.ITurnHandler;
import com.monopoly.model.GameDifficulty;
import com.monopoly.model.finance.Bank;
import com.monopoly.model.player.AIPlayer;
import com.monopoly.model.player.Player;
import com.monopoly.model.tile.OwnableTile;
import com.monopoly.model.tile.PropertyTile;
import com.monopoly.model.tile.Tile;
import com.monopoly.strategy.ConservativeBuyStrategy;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * The bot "brain": picks one command at a time. Buying and building decisions are delegated to the
 * bot's {@link IBuyStrategy}; everything else (jail, debt, cards) is shared logic.
 */
public class BotTurnHandler implements ITurnHandler {

    /** After this many actions in one turn the bot stops managing properties and just moves on. */
    private static final int MAX_MANAGEMENT_ACTIONS = 15;
    private static final int REDEEM_RESERVE = 400;

    /** A command a bot wants to send. */
    public record BotMove(Player bot, GameCommand command) {
    }

    /**
     * Finds the next thing any bot has to do: bid in an auction, answer a trade offer,
     * or play its own turn. Empty when the game is waiting for a human.
     */
    public Optional<BotMove> nextBotMove(GameController game) {
        if (game.isGameOver()) return Optional.empty();

        Auction auction = game.getAuction();
        if (game.getPhase() == TurnPhase.AUCTION && auction != null) {
            OwnableTile tile = (OwnableTile) game.getContext().getBoard().getTile(auction.getTileIndex());
            for (String id : auction.getParticipants()) {
                Player p = game.getContext().findPlayer(id).orElse(null);
                if (p != null && p.isBot() && !auction.hasBid(id)) {
                    int bid = Math.min(Math.max(0, p.getBalance()), strategyOf(p).maxAuctionBid(tile, p));
                    return Optional.of(new BotMove(p, GameCommand.bid(bid)));
                }
            }
            return Optional.empty();
        }

        TradeOffer trade = game.getOpenTrade();
        if (trade != null) {
            Player target = game.getContext().findPlayer(trade.toId()).orElse(null);
            if (target != null && target.isBot()) {
                boolean accept = isGoodTrade(game, trade, target);
                return Optional.of(new BotMove(target, GameCommand.of(accept ? ActionType.ACCEPT_TRADE : ActionType.REJECT_TRADE)));
            }
        }

        Player current = game.getCurrentPlayer();
        if (current.isBot()) {
            GameCommand command = nextCommand(game, current);
            if (command != null) return Optional.of(new BotMove(current, command));
        }
        return Optional.empty();
    }

    @Override
    public GameCommand nextCommand(GameController game, Player player) {
        IBuyStrategy strategy = strategyOf(player);

        return switch (game.getPhase()) {
            case WAITING_ROLL -> beforeRoll(game, player);
            case AWAITING_DECISION -> decide(game, player, strategy);
            case POST_ROLL -> afterRoll(game, player, strategy);
            case AUCTION, GAME_OVER -> null;
        };
    }

    private static IBuyStrategy strategyOf(Player player) {
        return player instanceof AIPlayer ai ? ai.getBuyStrategy() : new ConservativeBuyStrategy();
    }

    // ── trade evaluation ──

    /** Bots accept when what they get is worth at least 15% more than what they give. */
    private boolean isGoodTrade(GameController game, TradeOffer offer, Player bot) {
        if (bot.getBalance() < offer.getCash()) return false;
        List<Tile> tiles = game.getContext().getBoard().getTiles();
        double received = offer.giveCash();
        for (int i : offer.giveTiles()) received += tileValue((OwnableTile) tiles.get(i), bot, true);
        double given = offer.getCash();
        for (int i : offer.getTiles()) given += tileValue((OwnableTile) tiles.get(i), bot, false);
        return received >= given * 1.15 && received > 0;
    }

    /** Price-based value; a street that completes (or would break) the bot's colour group is worth much more. */
    private double tileValue(OwnableTile tile, Player bot, boolean gaining) {
        double value = tile.isMortgaged() ? tile.getPrice() - tile.getRedeemCost() : tile.getPrice();
        if (tile instanceof PropertyTile street) {
            long owned = bot.getProperties().stream().filter(p -> p.getColorGroup().equals(street.getColorGroup())).count();
            boolean completes = gaining && owned + 1 == street.getGroupSize();
            boolean breaks = !gaining && owned == street.getGroupSize();
            if (completes || breaks) value *= 2.0;
            else if (owned > 0) value *= 1.3;
        }
        return value;
    }

    private GameCommand beforeRoll(GameController game, Player player) {
        if (!player.isInJail()) return GameCommand.of(ActionType.ROLL);

        if (player.getJailFreeCards() > 0) return GameCommand.of(ActionType.USE_JAIL_CARD);
        if (game.getConfig().difficulty() == GameDifficulty.HARD && player.getHardModeSwapCards() > 0) {
            Optional<Player> target = richestOpponent(game, player, true);
            if (target.isPresent()) return GameCommand.swapCard(target.get().getId());
        }
        if (player.getBalance() >= game.getConfig().bailAmount() * 6) return GameCommand.of(ActionType.PAY_BAIL);
        return GameCommand.of(ActionType.ROLL);
    }

    private GameCommand decide(GameController game, Player player, IBuyStrategy strategy) {
        PendingDecision pending = game.getPendingDecision();
        return switch (pending.type()) {
            case BUY -> {
                OwnableTile tile = (OwnableTile) game.getContext().getBoard().getTile(pending.tileIndex());
                boolean buy = player.getBalance() >= tile.getPrice() && strategy.shouldBuy(tile, player);
                yield GameCommand.of(buy ? ActionType.BUY : ActionType.DECLINE_BUY);
            }
            case AIRPLANE -> GameCommand.onTile(ActionType.CHOOSE_TILE, bestFlightDestination(game, player, strategy));
            case TARGET_PLAYER -> {
                Player target = pending.card().validTargets(player, game.getContext()).stream()
                        .max(Comparator.comparingInt(Player::getNetWorth))
                        .orElseThrow();
                yield GameCommand.choosePlayer(target.getId(), false);
            }
        };
    }

    private GameCommand afterRoll(GameController game, Player player, IBuyStrategy strategy) {
        boolean mayManage = game.getActionsThisTurn() < MAX_MANAGEMENT_ACTIONS;

        if (player.getBalance() < 0 && mayManage) {
            Optional<GameCommand> raise = raiseMoney(player);
            if (raise.isPresent()) return raise.get();
        }
        if (player.getBalance() >= 0 && mayManage) {
            Optional<OwnableTile> redeem = player.getOwnedTiles().stream()
                    .filter(OwnableTile::isMortgaged)
                    .filter(t -> player.getBalance() - t.getRedeemCost() >= REDEEM_RESERVE)
                    .findFirst();
            if (redeem.isPresent()) return GameCommand.onTile(ActionType.REDEEM, redeem.get().getPosition());

            // Build evenly: always on the street with the fewest houses first.
            Bank bank = game.getContext().getBank();
            Optional<PropertyTile> build = player.getProperties().stream()
                    .filter(p -> p.getHouses() < PropertyTile.MAX_HOUSES ? bank.getHousePool() > 0 : bank.getHotelPool() > 0)
                    .filter(p -> strategy.shouldBuildHouse(p, player))
                    .min(Comparator.comparingInt(PropertyTile::getHouses));
            if (build.isPresent()) return GameCommand.onTile(ActionType.BUILD_HOUSE, build.get().getPosition());
        }
        return GameCommand.of(game.canRollAgain() ? ActionType.ROLL : ActionType.END_TURN);
    }

    /** Sell buildings first, then mortgage the cheapest tile. */
    private Optional<GameCommand> raiseMoney(Player player) {
        Optional<PropertyTile> withHouses = player.getProperties().stream()
                .filter(p -> p.getHouses() > 0)
                .max(Comparator.comparingInt(PropertyTile::getHouses));
        if (withHouses.isPresent()) {
            return Optional.of(GameCommand.onTile(ActionType.SELL_HOUSE, withHouses.get().getPosition()));
        }
        return player.getOwnedTiles().stream()
                .filter(OwnableTile::canMortgage)
                .min(Comparator.comparingInt(OwnableTile::getPrice))
                .map(t -> GameCommand.onTile(ActionType.MORTGAGE, t.getPosition()));
    }

    /** Fly to the most expensive unowned tile the strategy would buy, otherwise to GO for the bonus. */
    private int bestFlightDestination(GameController game, Player player, IBuyStrategy strategy) {
        List<Tile> tiles = game.getContext().getBoard().getTiles();
        return tiles.stream()
                .filter(OwnableTile.class::isInstance)
                .map(OwnableTile.class::cast)
                .filter(t -> !t.isOwned() && strategy.shouldBuy(t, player))
                .max(Comparator.comparingInt(OwnableTile::getPrice))
                .map(Tile::getPosition)
                .orElse(0);
    }

    private Optional<Player> richestOpponent(GameController game, Player player, boolean mustBeFree) {
        return game.getContext().getOtherPlayers(player).stream()
                .filter(p -> !mustBeFree || !p.isInJail())
                .max(Comparator.comparingInt(Player::getNetWorth));
    }
}
