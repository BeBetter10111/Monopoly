package com.monopoly.dice;

import java.util.Random;

/**
 * Two six-sided dice. Rolled on the server only, so clients cannot cheat.
 * {@link #nextFace()} is protected so tests can plug in fixed rolls.
 */
public class Dice {

    private static final int SIDES = 6;
    private final Random random;
    private final int[] lastRoll = {1, 1};
    private int consecutiveDoubles = 0;

    public Dice() {
        this(new Random());
    }

    public Dice(Random random) {
        this.random = random;
    }

    protected int nextFace() {
        return random.nextInt(SIDES) + 1;
    }

    public int[] roll() {
        lastRoll[0] = nextFace();
        lastRoll[1] = nextFace();

        if (isDouble()) {
            consecutiveDoubles++;
        } else {
            consecutiveDoubles = 0;
        }
        return lastRoll.clone();
    }

    public int getTotal() {
        return lastRoll[0] + lastRoll[1];
    }

    public boolean isDouble() {
        return lastRoll[0] == lastRoll[1];
    }

    public boolean isTripleDouble() {
        return consecutiveDoubles >= 3;
    }

    public int getConsecutiveDoubles() {
        return consecutiveDoubles;
    }

    public void resetConsecutiveDoubles() {
        consecutiveDoubles = 0;
    }

    public int[] getLastRoll() {
        return lastRoll.clone();
    }
}
