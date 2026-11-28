package com.monopoly;

import com.monopoly.dice.Dice;

import java.util.ArrayDeque;
import java.util.Deque;

/** Dice that return pre-programmed faces, for deterministic tests. */
public class FixedDice extends Dice {
    private final Deque<Integer> faces = new ArrayDeque<>();

    public FixedDice queue(int a, int b) {
        faces.addLast(a);
        faces.addLast(b);
        return this;
    }

    @Override
    protected int nextFace() {
        if (faces.isEmpty()) throw new IllegalStateException("FixedDice ran out of rolls");
        return faces.removeFirst();
    }
}
