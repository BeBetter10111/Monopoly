package com.monopoly.controller;

public enum ActionType {
    ROLL,
    BUY,
    DECLINE_BUY,
    CHOOSE_TILE,
    CHOOSE_PLAYER,
    PAY_BAIL,
    USE_JAIL_CARD,
    USE_SWAP_CARD,
    BUILD_HOUSE,
    SELL_HOUSE,
    MORTGAGE,
    REDEEM,
    PLACE_TRAP,
    BID,
    PROPOSE_TRADE,
    ACCEPT_TRADE,
    REJECT_TRADE,
    CANCEL_TRADE,
    END_TURN,
    DECLARE_BANKRUPTCY,
    /** Leave a running game; allowed at any time. */
    RESIGN
}
