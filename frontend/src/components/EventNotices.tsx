import { useEffect, useRef, useState } from 'react';
import type { EventView, GameView, PlayerView } from '../types';

/** Events that only fill the log (or have their own UI) and should not pop up. */
const QUIET = new Set(['AUCTION_BID', 'TRADE_PROPOSED', 'TURN_STARTED', 'DICE_ROLLED', 'PASSED_GO', 'GAME_STARTED']);

const ICONS: Record<string, string> = {
  JAILED: '🔒',
  TURN_SKIPPED: '❄️',
  TRAP_TRIGGERED: '🪤',
  HOUSE_SOLD: '🏚️',
  MOVED: '↔️',
  RENT_PAID: '💸',
  TAX_PAID: '💸',
  DEBT: '⚠️',
  BANKRUPT: '💥',
  AUCTION_WON: '🔨',
  TRADE_ACCEPTED: '🤝',
  TRADE_REJECTED: '✋',
  INFO: 'ℹ️',
};

interface Notice {
  seq: number;
  icon: string;
  text: string;
}

/**
 * Pops up things done to you while it is somebody else's turn (frozen, sent to jail, moved, charged money,
 * a building downgraded, trade answers...), so you notice them without reading the log.
 */
export default function EventNotices({ game, me }: { game: GameView; me: PlayerView | null }) {
  const [notices, setNotices] = useState<Notice[]>([]);
  const lastSeq = useRef<number | null>(null);

  useEffect(() => {
    const newest = game.log.length ? game.log[game.log.length - 1].seq : 0;
    if (lastSeq.current === null) {
      lastSeq.current = newest; // do not replay history after a refresh
      return;
    }
    if (!me) return;
    const fresh = game.log.filter((e: EventView) => e.seq > (lastSeq.current ?? 0));
    lastSeq.current = newest;

    const mine = fresh.filter((e) => {
      if (QUIET.has(e.type)) return false;
      const aboutMe = e.playerId === me.id;
      // During my own turn I am watching the board anyway.
      return aboutMe && game.currentPlayerId !== me.id;
    });
    if (mine.length === 0) return;
    setNotices((prev) => [...prev, ...mine.map((e) => ({ seq: e.seq, icon: ICONS[e.type] ?? 'ℹ️', text: e.message }))].slice(-3));
  }, [game.log, game.currentPlayerId, me]);

  useEffect(() => {
    if (notices.length === 0) return;
    const t = setTimeout(() => setNotices((prev) => prev.slice(1)), 5000);
    return () => clearTimeout(t);
  }, [notices]);

  if (notices.length === 0) return null;
  return (
    <div className="notices" role="status" aria-live="polite">
      {notices.map((n) => (
        <div key={n.seq} className="notice">
          <span aria-hidden>{n.icon}</span>
          <span>{n.text}</span>
          <button
            type="button"
            className="notice-close"
            aria-label="Dismiss"
            onClick={() => setNotices((prev) => prev.filter((x) => x.seq !== n.seq))}
          >
            ×
          </button>
        </div>
      ))}
    </div>
  );
}
