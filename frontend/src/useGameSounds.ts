import { useEffect, useRef } from 'react';
import { sfx, type Sfx } from './audio';
import type { GameView } from './types';

/** Plays a sound for each new game event (not for the history loaded when the page opens). */
export function useGameSounds(game: GameView, myId: string | null) {
  const lastSeq = useRef<number | null>(null);

  useEffect(() => {
    const newest = game.log.length ? game.log[game.log.length - 1].seq : 0;
    if (lastSeq.current === null) {
      lastSeq.current = newest;
      return;
    }
    const fresh = game.log.filter((e) => e.seq > (lastSeq.current ?? 0));
    lastSeq.current = newest;

    // One sound per update is enough; pick the most important.
    const priority: [string, Sfx][] = [
      ['GAME_OVER', 'win'],
      ['JAILED', 'jail'],
      ['TRAP_TRIGGERED', 'trap'],
      ['PROPERTY_BOUGHT', 'coin'],
      ['AUCTION_WON', 'coin'],
      ['HOUSE_BUILT', 'coin'],
      ['TRADE_ACCEPTED', 'coin'],
      ['CARD_DRAWN', 'card'],
      ['AUCTION_STARTED', 'bid'],
      ['DICE_ROLLED', 'dice'],
    ];
    const types = new Set(fresh.map((e) => e.type));
    const mineStarted = fresh.some((e) => e.type === 'TURN_STARTED' && e.playerId === myId);
    const hit = priority.find(([type]) => types.has(type));
    if (hit) sfx(hit[1]);
    else if (mineStarted) sfx('turn');
    else if (fresh.some((e) => e.type === 'TRADE_PROPOSED')) sfx('notify');

    // Your turn chime, slightly after the dice of the previous player.
    if (hit && mineStarted) setTimeout(() => sfx('turn'), 500);
  }, [game.log, myId]);
}
