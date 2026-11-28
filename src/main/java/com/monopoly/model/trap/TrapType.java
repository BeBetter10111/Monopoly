package com.monopoly.model.trap;

import com.monopoly.model.player.Player;

public enum TrapType {
    ICE, SPRING, SWAP;

    /** Factory method: creates the matching trap. */
    public Trap create(Player owner, int tilePosition) {
        return switch (this) {
            case ICE -> new IceTrap(owner, tilePosition);
            case SPRING -> new SpringTrap(owner, tilePosition, SpringTrap.Direction.BACKWARD);
            case SWAP -> new SwapTrap(owner, tilePosition);
        };
    }
}
