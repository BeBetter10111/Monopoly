import { useEffect, useState, type CSSProperties } from 'react';
import { GROUP_COLORS, PLAYER_COLORS, TOKEN_IMAGES, money, tileIcon } from '../boardMeta';
import type { ActionRequest, GameView, PlayerView } from '../types';

interface Props {
  game: GameView;
  me: PlayerView | null;
  busy: boolean;
  act: (action: ActionRequest) => void;
}

/** Sealed-bid auction: everybody bids once; amounts are revealed in the log when it closes. */
export default function AuctionPanel({ game, me, busy, act }: Props) {
  const auction = game.auction!;
  const tile = game.tiles[auction.tileIndex];
  const icon = tileIcon(tile);
  const [bid, setBid] = useState('');
  const [secondsLeft, setSecondsLeft] = useState(Math.ceil(auction.msLeft / 1000));

  // Count down locally from the time left reported by the server.
  useEffect(() => {
    const endsAt = Date.now() + auction.msLeft;
    const tick = () => setSecondsLeft(Math.max(0, Math.ceil((endsAt - Date.now()) / 1000)));
    tick();
    const t = setInterval(tick, 250);
    return () => clearInterval(t);
  }, [auction.id, auction.msLeft]);

  useEffect(() => setBid(''), [auction.id]);

  const canBid = me !== null && auction.participantIds.includes(me.id) && !auction.biddersDone.includes(me.id);
  const value = Number(bid);
  const valid = bid !== '' && Number.isInteger(value) && value >= 0 && value <= Math.max(0, me?.balance ?? 0);

  return (
    <div className="auction">
      <div className="auction-head">
        <span className="pill">Auction</span>
        <span className={`countdown${secondsLeft <= 5 ? ' urgent' : ''}`} aria-live="off">
          {secondsLeft}s
        </span>
      </div>

      <div className="auction-tile">
        {tile.colorGroup && <span className="swatch" style={{ background: GROUP_COLORS[tile.colorGroup] }} />}
        {icon && <img src={icon} alt="" />}
        <div>
          <strong>{tile.name}</strong>
          <small className="muted">List price {money(tile.price ?? 0)}</small>
        </div>
      </div>

      <ul className="bidders">
        {auction.participantIds.map((id) => {
          const p = game.players.find((x) => x.id === id)!;
          const done = auction.biddersDone.includes(id);
          return (
            <li key={id} style={{ '--pc': PLAYER_COLORS[p.colorIndex] } as CSSProperties}>
              <img src={TOKEN_IMAGES[p.tokenIndex]} alt="" />
              <span>{p.name}</span>
              <span className={done ? 'bid-done' : 'bid-wait'}>{done ? 'Bid placed' : 'Thinking...'}</span>
            </li>
          );
        })}
      </ul>

      {canBid ? (
        <form
          className="bid-form"
          onSubmit={(e) => {
            e.preventDefault();
            if (valid) act({ type: 'BID', amount: value });
          }}
        >
          <label className="bid-input">
            <span>$</span>
            <input
              type="number"
              inputMode="numeric"
              min={0}
              max={Math.max(0, me!.balance)}
              step={5}
              value={bid}
              onChange={(e) => setBid(e.target.value)}
              placeholder="Your bid"
              aria-label="Your bid in dollars"
              autoFocus
            />
          </label>
          <button className="btn btn-primary" type="submit" disabled={busy || !valid || value === 0}>
            Bid
          </button>
          <button className="btn" type="button" disabled={busy} onClick={() => act({ type: 'BID', amount: 0 })}>
            Pass
          </button>
          <small className="hint">One secret bid each. Highest bid wins; you have {money(Math.max(0, me!.balance))}.</small>
        </form>
      ) : (
        <p className="waiting-text">
          {me && auction.biddersDone.includes(me.id) ? 'Your bid is in. Waiting for the others...' : 'Waiting for bids...'}
        </p>
      )}
    </div>
  );
}
