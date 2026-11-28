package com.monopoly.model.card.chance;

import com.monopoly.context.GameContext;
import com.monopoly.model.card.ChanceCard;
import com.monopoly.model.player.Player;
import com.monopoly.observer.GameEventType;

public class RepairCard extends ChanceCard {
    private final int costPerHouse;
    private final int costPerHotel;

    public RepairCard(String description, int costPerHouse, int costPerHotel) {
        super(description);
        this.costPerHouse = costPerHouse;
        this.costPerHotel = costPerHotel;
    }

    @Override
    public void apply(Player player, GameContext context) {
        int houses = context.getHousesOwnedBy(player);
        int hotels = context.getHotelsOwnedBy(player);

        if (houses == 0 && hotels == 0) {
            context.log(GameEventType.INFO, player, player.getName() + " has no buildings - no repair fee.");
            return;
        }
        int total = houses * costPerHouse + hotels * costPerHotel;
        context.payToBank(player, total, "repairs");
    }
}
