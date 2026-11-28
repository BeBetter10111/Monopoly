package com.monopoly;

import com.monopoly.model.player.HumanPlayer;
import com.monopoly.model.player.Player;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PlayerTest {

    private Player newPlayer(int money) {
        return new HumanPlayer("p1", "Ann", money, 0);
    }

    @Test
    void passingGoPaysBonusOnce() {
        Player p = newPlayer(1000);
        p.setPosition(38);
        assertTrue(p.move(4));
        assertEquals(2, p.getPosition());
        assertEquals(1000 + Player.GO_BONUS, p.getBalance());
    }

    @Test
    void movingBackwardWrapsAndPaysNothing() {
        Player p = newPlayer(1000);
        p.setPosition(1);
        assertFalse(p.move(-3));
        assertEquals(38, p.getPosition());
        assertEquals(1000, p.getBalance());
    }

    @Test
    void advanceToAlwaysMovesForward() {
        Player p = newPlayer(0);
        p.setPosition(36);
        assertTrue(p.advanceTo(5));
        assertEquals(5, p.getPosition());
        assertEquals(Player.GO_BONUS, p.getBalance());
    }

    @Test
    void spendIsRefusedWhenTooPoor() {
        Player p = newPlayer(100);
        assertFalse(p.spend(150));
        assertEquals(100, p.getBalance());
        assertTrue(p.spend(100));
        assertEquals(0, p.getBalance());
    }

    @Test
    void chargeCanGoIntoDebtAndGraceRunsOut() {
        Player p = newPlayer(50);
        p.charge(80);
        assertEquals(-30, p.getBalance());
        assertTrue(p.isInDebt());
        p.startDebt(2);
        assertFalse(p.tickDebt());
        assertTrue(p.tickDebt());
    }

    @Test
    void debtClearsWhenBalanceRecovers() {
        Player p = newPlayer(0);
        p.charge(10);
        p.startDebt(3);
        p.receive(20);
        assertFalse(p.tickDebt());
        assertEquals(0, p.getDebtTurnsRemaining());
    }

    @Test
    void goToJailMovesToJailTile() {
        Player p = newPlayer(0);
        p.setPosition(30);
        p.goToJail();
        assertTrue(p.isInJail());
        assertEquals(Player.JAIL_POSITION, p.getPosition());
    }
}
