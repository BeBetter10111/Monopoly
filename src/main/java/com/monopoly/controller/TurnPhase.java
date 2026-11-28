package com.monopoly.controller;

public enum TurnPhase {
    /** Current player must roll (or, in jail, pay bail / use a card first). */
    WAITING_ROLL,
    /** A choice is pending: buy a tile, pick an airplane destination, pick a target player. */
    AWAITING_DECISION,
    /** Dice resolved. Player may build / mortgage / place a trap, roll again on doubles, or end the turn. */
    POST_ROLL,
    GAME_OVER
}
