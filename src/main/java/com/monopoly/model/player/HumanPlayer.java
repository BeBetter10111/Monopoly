package com.monopoly.model.player;

/**
 * A person playing from a browser. All decisions come from the UI.
 */
public class HumanPlayer extends Player {

    public HumanPlayer(String id, String name, int initialBalance, int tokenIndex) {
        super(id, name, initialBalance, tokenIndex);
    }

    @Override
    public boolean isBot() {
        return false;
    }
}
