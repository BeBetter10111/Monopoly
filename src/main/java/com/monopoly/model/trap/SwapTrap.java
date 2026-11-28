package com.monopoly.model.trap;


import com.monopoly.model.GameDifficulty;
import com.monopoly.model.player.Player;


public class SwapTrap extends Trap {


    public SwapTrap(Player owner, int tilePosition) {
        super(owner, tilePosition);
    }


    @Override
    public TrapEffect trigger(Player victim, GameDifficulty difficulty) {
        Player owner = getOwner();


        int ownerPosition = owner.getPosition();
        int victimPosition = victim.getPosition();


        owner.setPosition(victimPosition);
        victim.setPosition(ownerPosition);

        deactivate();
        return TrapEffect.none();
    }


    /** Swapping with an owner who sits in jail (or is out of the game) would break the jail rules. */
    @Override
    public boolean canTrigger(Player victim) {
        Player owner = getOwner();
        return owner != null && !owner.isBankrupt() && !owner.isInJail() && !victim.isInJail();
    }


    @Override
    public String getDescription() {
        return "Swap trap";
    }

    @Override
    public TrapType getType() {
        return TrapType.SWAP;
    }
}
