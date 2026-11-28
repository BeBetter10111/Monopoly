package com.monopoly.observer;

import com.monopoly.interfaces.IGameObserver;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * Keeps the most recent events so the UI can show a game log.
 */
public class UIObserver implements IGameObserver {

    private final int capacity;
    private final Deque<GameEvent> recent = new ArrayDeque<>();

    public UIObserver(int capacity) {
        this.capacity = Math.max(1, capacity);
    }

    @Override
    public synchronized void onGameEvent(GameEvent event) {
        recent.addLast(event);
        while (recent.size() > capacity) {
            recent.removeFirst();
        }
    }

    public synchronized List<GameEvent> getRecentEvents() {
        return new ArrayList<>(recent);
    }
}
