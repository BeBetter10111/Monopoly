package com.monopoly;

import com.monopoly.model.finance.Bank;
import com.monopoly.model.player.HumanPlayer;
import com.monopoly.model.player.Player;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BankTest {

    @Test
    void payGivesMoneyAndRecordsTransaction() {
        Bank bank = new Bank();
        Player p = new HumanPlayer("p1", "Ann", 0, 0);
        bank.pay(p, 200);
        assertEquals(200, p.getBalance());
        assertEquals(1, bank.getHistory().size());
        assertEquals(Bank.NAME, bank.getHistory().get(0).from());
    }

    @Test
    void housePoolNeverGoesNegative() {
        Bank bank = new Bank(1, 1);
        bank.useHouse();
        bank.useHouse();
        assertEquals(0, bank.getHousePool());
        bank.returnHouses(4);
        assertEquals(4, bank.getHousePool());
    }

    @Test
    void diceTotalHasMinimumOfTwo() {
        Bank bank = new Bank();
        bank.setLastDiceTotal(0);
        assertEquals(2, bank.getLastDiceTotal());
    }
}
