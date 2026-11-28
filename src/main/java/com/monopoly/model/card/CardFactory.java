package com.monopoly.model.card;

import com.monopoly.interfaces.ICard;
import com.monopoly.model.card.chance.AirplaneCard;
import com.monopoly.model.card.chance.GoToJailCard;
import com.monopoly.model.card.chance.JailFreeCard;
import com.monopoly.model.card.chance.MoneyCard;
import com.monopoly.model.card.chance.MoveCard;
import com.monopoly.model.card.chance.RepairCard;
import com.monopoly.model.card.chance.TargetPlayerCard;
import com.monopoly.model.card.chance.TargetPlayerCard.Effect;
import com.monopoly.model.card.community.BankMoneyCard;
import com.monopoly.model.card.community.CollectFromPlayersCard;
import com.monopoly.model.card.community.CommunityAirplaneCard;
import com.monopoly.model.card.community.CommunityJailFreeCard;
import com.monopoly.model.card.community.PayToPlayersCard;
import com.monopoly.model.card.community.SchoolFeeCard;
import com.monopoly.model.card.community.TaxCard;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public final class CardFactory {

    private CardFactory() {}

    public static CardDeck createChanceDeck() {
        return createChanceDeck(new Random());
    }

    public static CardDeck createChanceDeck(Random random) {
        List<ICard> cards = new ArrayList<>();

        // Di chuyển
        cards.add(new MoveCard("Advance to GO. Collect $200.", 0, true));
        cards.add(new MoveCard("Advance to Hanoi Station.", 5, true));
        cards.add(new MoveCard("Advance 3 spaces.", 3, false));
        cards.add(new MoveCard("Go back 3 spaces.", -3, false));

        // Tài chính
        cards.add(new MoneyCard("Bank pays you a dividend of $50.", 50));
        cards.add(new MoneyCard("Collect $200 salary.", 200));
        cards.add(new MoneyCard("Pay poor tax of $15.", -15));
        cards.add(new MoneyCard("Pay speeding fine of $15.", -15));

        // Sửa chữa nhà/khách sạn
        cards.add(new RepairCard("Make general repairs: $25 per house and $100 per hotel.", 25, 100));

        // Vào tù / ra tù
        cards.add(new GoToJailCard("Go directly to Jail!"));
        cards.add(new JailFreeCard("Get out of Jail free. Keep this card until needed."));

        // Máy bay
        cards.add(new AirplaneCard("Take a flight to any tile on the board!"));

        // Custom rule - chỉ định người khác
        cards.add(new TargetPlayerCard("Choose any player to send to Jail!", Effect.SEND_TO_JAIL));
        cards.add(new TargetPlayerCard("Choose any player to move 3 spaces forward or backward!", Effect.MOVE));
        cards.add(new TargetPlayerCard("Freeze any player for 1 turn!", Effect.FREEZE));
        cards.add(new TargetPlayerCard("Downgrade a house of another player by 1 level!", Effect.DOWNGRADE_HOUSE));
        cards.add(new TargetPlayerCard("Swap places with any player! (In Hard mode you keep this card to escape jail.)", Effect.SWAP));

        return new CardDeck(cards, random);
    }

    public static CardDeck createCommunityChestDeck() {
        return createCommunityChestDeck(new Random());
    }

    public static CardDeck createCommunityChestDeck(Random random) {
        List<ICard> cards = new ArrayList<>();

        cards.add(new BankMoneyCard("Bank error in your favor. Collect $200.", 200));
        cards.add(new BankMoneyCard("Income tax refund. Collect $20.", 20));
        cards.add(new BankMoneyCard("You won second prize in a beauty contest. Collect $10.", 10));

        // Trả tiền cho ngân hàng
        cards.add(new BankMoneyCard("Pay hospital fees of $100.", -100));

        // Thuế / học phí
        cards.add(new TaxCard("Pay your taxes of $75.", 75));
        cards.add(new SchoolFeeCard("School fees due. Pay $50.", 50));

        // Thu / trả tiền cho những người chơi khác
        cards.add(new CollectFromPlayersCard("It is your birthday! Collect $10 from each player.", 10));
        cards.add(new PayToPlayersCard("You are assessed for street repairs. Pay each player $40.", 40));

        // Vé ra tù / vé máy bay
        cards.add(new CommunityJailFreeCard("Get out of Jail free!"));
        cards.add(new CommunityAirplaneCard("Take a flight to any tile on the board!"));

        return new CardDeck(cards, random);
    }
}
