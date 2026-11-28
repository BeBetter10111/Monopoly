import type { CSSProperties } from 'react';
import { PLAYER_COLORS, TOKEN_IMAGES, money } from '../boardMeta';
import type { ActionRequest, GameView, PendingView, PlayerView } from '../types';

interface Props {
  game: GameView;
  me: PlayerView;
  pending: PendingView;
  busy: boolean;
  act: (action: ActionRequest) => void;
}

/** What each "target a player" card does, shown before the player picks someone. */
const EFFECTS: Record<string, { title: string; help: string; verb: string }> = {
  SEND_TO_JAIL: { title: 'Send a player to jail', help: 'They go straight to jail and must get out like everyone else.', verb: 'Jail' },
  MOVE: { title: 'Move a player 3 spaces', help: 'Push them 3 tiles forward or back. Passing GO still pays them $200.', verb: 'Move' },
  FREEZE: { title: 'Freeze a player', help: 'They skip their next turn completely.', verb: 'Freeze' },
  DOWNGRADE_HOUSE: {
    title: 'Downgrade a building',
    help: 'Their most built-up city loses one level (hotel → 4 houses, house → one less).',
    verb: 'Downgrade',
  },
  SWAP: { title: 'Swap places', help: 'You and the chosen player trade positions on the board.', verb: 'Swap' },
};

function whyNot(effect: string, p: PlayerView): string {
  if (effect === 'DOWNGRADE_HOUSE') return 'no buildings';
  return p.inJail ? 'in jail' : 'not possible';
}

export default function TargetPicker({ game, me, pending, busy, act }: Props) {
  const effect = pending.cardEffect ?? '';
  const info = EFFECTS[effect] ?? { title: 'Choose a player', help: pending.message, verb: 'Choose' };
  const others = game.players.filter((p) => p.id !== me.id && !p.bankrupt);
  const buildings = (id: string) => game.tiles.filter((t) => t.ownerId === id).reduce((n, t) => n + t.houses, 0);

  return (
    <div className="decision target-picker">
      <p className="status-text">{info.title}</p>
      <small className="hint">{info.help}</small>
      <ul className="target-cards">
        {others.map((p) => {
          const allowed = pending.targetIds.includes(p.id);
          return (
            <li key={p.id} className={allowed ? '' : 'disabled'} style={{ '--pc': PLAYER_COLORS[p.colorIndex] } as CSSProperties}>
              <img src={TOKEN_IMAGES[p.tokenIndex]} alt="" />
              <span className="target-name">
                {p.name}
                <small className="muted">
                  {money(p.balance)}
                  {effect === 'DOWNGRADE_HOUSE' && ` · ${buildings(p.id)} building level(s)`}
                  {p.frozenTurns > 0 && ' · frozen'}
                </small>
              </span>
              {!allowed ? (
                <span className="target-why">{whyNot(effect, p)}</span>
              ) : effect === 'MOVE' ? (
                <span className="btn-row">
                  <button
                    className="btn btn-sm"
                    type="button"
                    disabled={busy}
                    onClick={() => act({ type: 'CHOOSE_PLAYER', targetPlayerId: p.id, forward: false })}
                  >
                    3 back
                  </button>
                  <button
                    className="btn btn-sm"
                    type="button"
                    disabled={busy}
                    onClick={() => act({ type: 'CHOOSE_PLAYER', targetPlayerId: p.id, forward: true })}
                  >
                    3 forward
                  </button>
                </span>
              ) : (
                <button
                  className="btn btn-sm btn-primary"
                  type="button"
                  disabled={busy}
                  onClick={() => act({ type: 'CHOOSE_PLAYER', targetPlayerId: p.id })}
                >
                  {info.verb}
                </button>
              )}
            </li>
          );
        })}
      </ul>
    </div>
  );
}
