package com.monopoly.model.card;

import com.monopoly.interfaces.ICard;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections; // Dùng để lấy method shuffle (trộn)
import java.util.Deque;       // Dùng để duyệt 2 chiều
import java.util.List;
import java.util.Random;

public class CardDeck {
    private final List<ICard> allCards; // Lưu lại nguyên bộ bài gốc để dùng refill
    private final Random random;
    private Deque<ICard> cards;         // Bộ bài đang dùng

    public CardDeck(List<ICard> cards) {
        this(cards, new Random());
    }

    public CardDeck(List<ICard> cards, Random random) {
        this.allCards = new ArrayList<>(cards);
        this.random = random;
        this.cards = new ArrayDeque<>(cards);
        shuffle();
    }

    /** Rút bài. Hết bài thì xào lại bộ gốc. */
    public ICard draw() {
        if (cards.isEmpty()) {
            refill();
        }
        return cards.poll();
    }

    /** Collections.shuffle chỉ hoạt động với List nên phải đổi Deque -> List. */
    public void shuffle() {
        List<ICard> list = new ArrayList<>(cards);
        Collections.shuffle(list, random);
        cards = new ArrayDeque<>(list);
    }

    public void refill() {
        cards = new ArrayDeque<>(allCards);
        shuffle();
    }

    public int size() {
        return cards.size();
    }
}
