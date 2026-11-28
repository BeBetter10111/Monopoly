package com.monopoly.model.trap;


import com.monopoly.model.GameDifficulty;
import com.monopoly.model.player.Player;


public abstract class Trap {


    private final Player owner;
    private final int tilePosition;
    private boolean active;


    public Trap(Player owner, int tilePosition) {
        this.owner = owner;
        this.tilePosition = tilePosition;
        this.active = true;
    }


    public abstract TrapEffect trigger(Player victim, GameDifficulty difficulty);


    public abstract String getDescription();


    public abstract TrapType getType();


    /** Some traps only make sense in certain situations; when this returns false the trap stays and waits. */
    public boolean canTrigger(Player victim) {
        return true;
    }


    public Player getOwner() {
        return owner;
    }


    public int getTilePosition() {
        return tilePosition;
    }


    public boolean isActive() {
        return active;
    }


    public void deactivate() {
        this.active = false;
    }
}
