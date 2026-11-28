package com.monopoly.interfaces;

/**
 * Minimal contract every player (human or bot) exposes to the rest of the game.
 */
public interface IPlayer {
    String getId();
    String getName();
    int getBalance();
    int getPosition();
    boolean isBot();

    /**
     * Moves the player forward (positive) or backward (negative) around the board.
     *
     * @return true if the player passed or landed on GO while moving forward
     */
    boolean move(int steps);
}
