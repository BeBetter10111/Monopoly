package com.monopoly.controller;

/**
 * Thrown when a player asks for something the rules do not allow right now.
 * The message is shown to the player.
 */
public class GameRuleException extends RuntimeException {
    public GameRuleException(String message) {
        super(message);
    }
}
