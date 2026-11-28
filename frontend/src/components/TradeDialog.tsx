import { useMemo, useState, type CSSProperties } from 'react';
import { GROUP_COLORS, PLAYER_COLORS, TOKEN_IMAGES, money, tradableTiles } from '../boardMeta';
import type { ActionRequest, GameView, PlayerView, TileView } from '../types';

interface Props {
  game: GameView;
  me: PlayerView;
  busy: boolean;
  act: (action: ActionRequest) => void;
  onClose: () => void;
}

function TilePicker({ tiles, selected, toggle, empty }: { tiles: TileView[]; selected: number[]; toggle: (i: number) => void; empty: string }) {
  if (tiles.length === 0) return <p className="hint">{empty}</p>;
  return (
    <ul className="trade-tiles">
      {tiles.map((t) => (
        <li key={t.index}>
          <label>
            <input type="checkbox" checked={selected.includes(t.index)} onChange={() => toggle(t.index)} />
            <span className="swatch" style={{ background: t.colorGroup ? GROUP_COLORS[t.colorGroup] : '#b8a882' }} />
            <span className="trade-tile-name">{t.name}</span>
            <small className="muted">
              {money(t.price ?? 0)}
              {t.mortgaged ? ' · M' : ''}
            </small>
          </label>
        </li>
      ))}
    </ul>
  );
}

export default function TradeDialog({ game, me, busy, act, onClose }: Props) {
  const others = game.players.filter((p) => p.id !== me.id && !p.bankrupt);
  const [targetId, setTargetId] = useState(others[0]?.id ?? '');
  const [give, setGive] = useState<number[]>([]);
  const [get, setGet] = useState<number[]>([]);
  const [giveCash, setGiveCash] = useState('');
  const [getCash, setGetCash] = useState('');

  const target = others.find((p) => p.id === targetId) ?? null;
  const myTiles = useMemo(() => tradableTiles(game, me.id), [game, me.id]);
  const theirTiles = useMemo(() => (target ? tradableTiles(game, target.id) : []), [game, target]);

  const toggle = (list: number[], set: (v: number[]) => void) => (i: number) =>
    set(list.includes(i) ? list.filter((x) => x !== i) : [...list, i]);

  const giveCashN = Number(giveCash || 0);
  const getCashN = Number(getCash || 0);
  const cashOk =
    Number.isInteger(giveCashN) && Number.isInteger(getCashN) && giveCashN >= 0 && getCashN >= 0 && giveCashN <= Math.max(0, me.balance);
  const valid = target !== null && cashOk && give.length + get.length > 0;

  function submit() {
    if (!valid || !target) return;
    act({
      type: 'PROPOSE_TRADE',
      trade: { toPlayerId: target.id, giveTiles: give, giveCash: giveCashN, getTiles: get, getCash: getCashN },
    });
    onClose();
  }

  return (
    <div className="overlay" role="dialog" aria-modal="true" aria-labelledby="trade-title" onClick={onClose}>
      <div className="card trade-dialog" onClick={(e) => e.stopPropagation()}>
        <div className="tile-details-head">
          <h2 id="trade-title" className="panel-title">
            Propose a trade
          </h2>
          <button className="icon-btn" type="button" onClick={onClose} aria-label="Close">
            ×
          </button>
        </div>

        <div className="segmented trade-targets" role="radiogroup" aria-label="Trade with">
          {others.map((p) => (
            <button
              key={p.id}
              type="button"
              role="radio"
              aria-checked={p.id === targetId}
              className={p.id === targetId ? 'selected' : ''}
              style={{ '--pc': PLAYER_COLORS[p.colorIndex] } as CSSProperties}
              onClick={() => {
                setTargetId(p.id);
                setGet([]);
              }}
            >
              <img src={TOKEN_IMAGES[p.tokenIndex]} alt="" className="inline-icon" /> {p.name}
            </button>
          ))}
        </div>

        <div className="trade-columns">
          <section>
            <h3>You give</h3>
            <TilePicker tiles={myTiles} selected={give} toggle={toggle(give, setGive)} empty="You have no tradable tiles." />
            <label className="cash-field">
              <span>+ cash</span>
              <input type="number" min={0} step={10} inputMode="numeric" value={giveCash} onChange={(e) => setGiveCash(e.target.value)} placeholder="0" />
            </label>
            <small className="hint">You have {money(me.balance)}</small>
          </section>
          <section>
            <h3>You get</h3>
            <TilePicker
              tiles={theirTiles}
              selected={get}
              toggle={toggle(get, setGet)}
              empty={target ? `${target.name} has no tradable tiles.` : ''}
            />
            <label className="cash-field">
              <span>+ cash</span>
              <input type="number" min={0} step={10} inputMode="numeric" value={getCash} onChange={(e) => setGetCash(e.target.value)} placeholder="0" />
            </label>
            {target && <small className="hint">{target.name} has {money(target.balance)}</small>}
          </section>
        </div>

        <p className="hint">Streets can only be traded when their colour group has no buildings. The offer expires at the end of your turn.</p>
        <div className="btn-row">
          <button className="btn btn-primary" type="button" disabled={busy || !valid} onClick={submit}>
            Send offer
          </button>
          <button className="btn" type="button" onClick={onClose}>
            Cancel
          </button>
        </div>
      </div>
    </div>
  );
}
