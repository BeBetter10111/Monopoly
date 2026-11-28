import { useEffect, useRef } from 'react';
import type { GameView } from '../types';
import { PLAYER_COLORS } from '../boardMeta';

export default function LogPanel({ game }: { game: GameView }) {
  const listRef = useRef<HTMLOListElement>(null);
  const lastSeq = game.log.length ? game.log[game.log.length - 1].seq : 0;

  useEffect(() => {
    const el = listRef.current;
    if (el) el.scrollTop = el.scrollHeight;
  }, [lastSeq]);

  const colorOf = (id: string | null) => {
    const p = game.players.find((x) => x.id === id);
    return p ? PLAYER_COLORS[p.colorIndex] : 'transparent';
  };

  return (
    <section className="panel log-panel">
      <h2 className="panel-title">Game log</h2>
      <ol className="log" ref={listRef} aria-live="polite">
        {game.log.map((e) => (
          <li key={e.seq} className={`log-${e.type.toLowerCase()}`} style={{ borderLeftColor: colorOf(e.playerId) }}>
            {e.message}
          </li>
        ))}
      </ol>
    </section>
  );
}
