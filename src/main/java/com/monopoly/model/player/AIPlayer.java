package com.monopoly.model.player;

import com.monopoly.interfaces.IBuyStrategy;

/**
 * A bot. Its buying behaviour is injected as an {@link IBuyStrategy} (Strategy pattern),
 * so the same class can play aggressively or conservatively.
 */
public class AIPlayer extends Player {

    private final IBuyStrategy buyStrategy;

    public AIPlayer(String id, String name, int initialBalance, int tokenIndex, IBuyStrategy buyStrategy) {
        super(id, name, initialBalance, tokenIndex);
        this.buyStrategy = buyStrategy;
    }

    public IBuyStrategy getBuyStrategy() {
        return buyStrategy;
    }

    @Override
    public boolean isBot() {
        return true;
    }
}
