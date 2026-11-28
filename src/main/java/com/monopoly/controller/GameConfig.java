package com.monopoly.controller;

import com.monopoly.model.GameDifficulty;

/**
 * All tunable numbers of one game in a single place.
 *
 * @param initialCapital  money each player starts with
 * @param bailAmount      price to leave jail
 * @param maxJailTurns    failed doubles attempts before bail is forced
 * @param trapCost        price to place a trap on one of your tiles
 * @param debtGraceTurns  own turns a player may stay below $0 before going bankrupt
 * @param maxTurns        safety limit: after this many turns the richest player wins (0 = no limit)
 */
public record GameConfig(GameDifficulty difficulty,
                         int initialCapital,
                         int bailAmount,
                         int maxJailTurns,
                         int trapCost,
                         int debtGraceTurns,
                         int maxTurns) {

    public static GameConfig forDifficulty(GameDifficulty difficulty) {
        return switch (difficulty) {
            case EASY -> new GameConfig(GameDifficulty.EASY, 1500, 50, 3, 100, 3, 200);
            case HARD -> new GameConfig(GameDifficulty.HARD, 1000, 100, 3, 150, 2, 160);
        };
    }
}
