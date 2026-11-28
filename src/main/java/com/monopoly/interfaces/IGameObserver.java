package com.monopoly.interfaces;

import com.monopoly.observer.GameEvent;

/**
 * Observer pattern: notified about everything that happens in a game.
 */
public interface IGameObserver {
    void onGameEvent(GameEvent event);
}
