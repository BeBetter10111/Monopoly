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

    @Override
    public GameCommand nextCommand(GameController game, Player player) {
        IBuyStrategy strategy = player instanceof AIPlayer ai ? ai.getBuyStrategy() : new ConservativeBuyStrategy();

        return switch (game.getPhase()) {
            case WAITING_ROLL -> beforeRoll(game, player);
            case AWAITING_DECISION -> decide(game, player, strategy);
            case POST_ROLL -> afterRoll(game, player, strategy);
            case GAME_OVER -> null;
        };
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
                Player target = richestOpponent(game, player, false).orElseThrow();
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
