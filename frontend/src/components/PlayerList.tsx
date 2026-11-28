import type { CSSProperties } from 'react';
import { PLAYER_COLORS, TOKEN_IMAGES, money } from '../boardMeta';
import type { GameView } from '../types';

export default function PlayerList({ game, myId }: { game: GameView; myId: string | null }) {
  return (
    <section className="panel">
      <h2 className="panel-title">Players</h2>
      <ul className="player-list">
        {game.players.map((p) => {
          const owned = game.tiles.filter((t) => t.ownerId === p.id).length;
          return (
            <li
              key={p.id}
              className={`player-row${p.id === game.currentPlayerId ? ' current' : ''}${p.bankrupt ? ' out' : ''}`}
              style={{ '--pc': PLAYER_COLORS[p.colorIndex] } as CSSProperties}
            >
              <img src={TOKEN_IMAGES[p.tokenIndex]} alt="" className="player-token" />
              <div className="player-main">
                <div className="player-name">
                  {p.name}
                  {p.id === myId && <span className="tag">you</span>}
                  {p.bot && <span className="tag">bot</span>}
                </div>
                <div className="player-badges">
                  {p.bankrupt && <span className="badge danger">Out</span>}
                  {!p.bankrupt && game.awayPlayerIds.includes(p.id) && (
                    <span className="badge away" title="Missed their turns - the server plays for them">
                      Away
                    </span>
                  )}
                  {p.inJail && <span className="badge">In jail{p.jailTurns > 0 ? ` (${p.jailTurns})` : ''}</span>}
                  {p.frozenTurns > 0 && <span className="badge ice">Frozen {p.frozenTurns}</span>}
                  {p.balance < 0 && !p.bankrupt && <span className="badge danger">Debt: {p.debtTurnsRemaining} turn(s)</span>}
                  {p.jailFreeCards > 0 && <span className="badge">Jail card x{p.jailFreeCards}</span>}
                  {p.swapCards > 0 && <span className="badge">Swap x{p.swapCards}</span>}
                  {!p.bankrupt && <span className="badge subtle">{owned} tiles</span>}
                </div>
              </div>
              <div className="player-money">
                <span className={p.balance < 0 ? 'money-neg' : 'money-pos'}>{money(p.balance)}</span>
                <small title="Cash + mortgage value of tiles + half the building cost">worth {money(p.netWorth)}</small>
              </div>
            </li>
          );
        })}
      </ul>
    </section>
  );
}
