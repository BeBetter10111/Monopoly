import { money } from '../boardMeta';
import type { ActionRequest, GameView, PlayerView } from '../types';

interface Props {
  game: GameView;
  me: PlayerView | null;
  busy: boolean;
  act: (action: ActionRequest) => void;
}

/** Shows the open trade offer to everyone; the receiver can accept / reject, the sender can withdraw. */
export default function TradeBanner({ game, me, busy, act }: Props) {
  const trade = game.trade;
  if (!trade) return null;
  const from = game.players.find((p) => p.id === trade.fromId)!;
  const to = game.players.find((p) => p.id === trade.toId)!;
  const names = (tiles: number[], cash: number) => {
    const parts = tiles.map((i) => game.tiles[i].name);
    if (cash > 0) parts.push(money(cash));
    return parts.length ? parts.join(', ') : 'nothing';
  };
  const forMe = me?.id === to.id;
  const mine = me?.id === from.id;

  return (
    <section className={`panel trade-banner${forMe ? ' for-me' : ''}`} aria-live="polite">
      <h2 className="panel-title">{forMe ? 'Trade offer for you' : 'Trade offer'}</h2>
      <dl className="facts">
        <dt>{forMe ? 'You get' : `${from.name} gives`}</dt>
        <dd>{names(trade.giveTiles, trade.giveCash)}</dd>
        <dt>{forMe ? 'You give' : `${to.name} gives`}</dt>
        <dd>{names(trade.getTiles, trade.getCash)}</dd>
      </dl>
      {forMe && (
        <div className="btn-row">
          <button className="btn btn-primary" type="button" disabled={busy} onClick={() => act({ type: 'ACCEPT_TRADE' })}>
            Accept
          </button>
          <button className="btn" type="button" disabled={busy} onClick={() => act({ type: 'REJECT_TRADE' })}>
            Reject
          </button>
        </div>
      )}
      {mine && (
        <div className="btn-row">
          <span className="muted">Waiting for {to.name}...</span>
          <button className="btn btn-sm" type="button" disabled={busy} onClick={() => act({ type: 'CANCEL_TRADE' })}>
            Withdraw
          </button>
        </div>
      )}
      {!forMe && !mine && <p className="hint">Between {from.name} and {to.name}.</p>}
    </section>
  );
}
