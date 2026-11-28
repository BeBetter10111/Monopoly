package com.monopoly.room;

import com.monopoly.interfaces.IBuyStrategy;
import com.monopoly.strategy.AggressiveBuyStrategy;
import com.monopoly.strategy.ConservativeBuyStrategy;

public enum BotMode {
    AGGRESSIVE, CONSERVATIVE, NONE;

    public IBuyStrategy createStrategy() {
        return this == AGGRESSIVE ? new AggressiveBuyStrategy() : new ConservativeBuyStrategy();
    }
}
