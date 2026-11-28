import { useState } from 'react';
import { GROUP_COLORS, TRAP_INFO, money, tileIcon } from '../boardMeta';
import type { ActionRequest, GameView, PlayerView, TileView, TrapType } from '../types';

interface Props {
  tile: TileView;
  game: GameView;
  me: PlayerView | null;
  canManage: boolean;
  busy: boolean;
  act: (action: ActionRequest) => void;
  onClose: () => void;
}

const TYPE_LABEL: Record<string, string> = {
  PROPERTY: 'City',
  RAILROAD: 'Station',
  UTILITY: 'Utility',
  TAX: 'Tax',
  CHANCE: 'Chance',
  COMMUNITY_CHEST: 'Community Chest',
  GO: 'Start',
  JAIL: 'Jail',
  FREE_PARKING: 'Free rest',
  GO_TO_JAIL: 'Go to jail',
};

const RENT_LABELS = ['Rent', '1 house', '2 houses', '3 houses', '4 houses', 'Hotel'];

export default function TileDetails({ tile, game, me, canManage, busy, act, onClose }: Props) {
  const [trapType, setTrapType] = useState<TrapType>('ICE');
  const owner = game.players.find((p) => p.id === tile.ownerId) ?? null;
  const trapOwner = tile.trap ? game.players.find((p) => p.id === tile.trap!.ownerId) : null;
  const mine = me !== null && tile.ownerId === me.id;
  const icon = tileIcon(tile);

  const group = tile.colorGroup ? game.tiles.filter((t) => t.colorGroup === tile.colorGroup) : [];
  const ownsGroup = mine && group.length > 0 && group.every((t) => t.ownerId === me!.id && !t.mortgaged);
  const myActiveTrap = me ? game.tiles.some((t) => t.trap?.ownerId === me.id) : false;
  const balance = me?.balance ?? 0;

  return (
    <section className="panel tile-details" aria-label={`${tile.name} details`}>
      <div className="tile-details-head">
        {tile.colorGroup && <span className="swatch" style={{ background: GROUP_COLORS[tile.colorGroup] }} />}
        {icon && <img src={icon} alt="" className="detail-icon" />}
        <div>
          <h2 className="panel-title">{tile.name}</h2>
          <small className="muted">{TYPE_LABEL[tile.type] ?? tile.type}</small>
        </div>
        <button className="icon-btn" type="button" onClick={onClose} aria-label="Close details">
          ×
        </button>
      </div>

      <dl className="facts">
        {tile.price !== null && (
          <>
            <dt>Price</dt>
            <dd>{money(tile.price)}</dd>
          </>
        )}
        {tile.taxAmount !== null && (
          <>
            <dt>Tax</dt>
            <dd>{money(tile.taxAmount)}</dd>
          </>
        )}
        {tile.price !== null && (
          <>
            <dt>Owner</dt>
            <dd>{owner ? owner.name : 'Bank (for sale)'}</dd>
          </>
        )}
        {tile.currentRent !== null && (
          <>
            <dt>Rent now</dt>
            <dd>{money(tile.currentRent)}</dd>
          </>
        )}
        {tile.type === 'RAILROAD' && (
          <>
            <dt>Rent</dt>
            <dd>$25 / 50 / 100 / 200 for 1-4 stations</dd>
          </>
        )}
        {tile.type === 'UTILITY' && (
          <>
            <dt>Rent</dt>
            <dd>Dice x4 (x10 with both utilities)</dd>
          </>
        )}
        {tile.houseCost !== null && (
          <>
            <dt>House cost</dt>
            <dd>{money(tile.houseCost)}</dd>
          </>
        )}
        {tile.mortgageValue !== null && (
          <>
            <dt>Mortgage</dt>
            <dd>
              {money(tile.mortgageValue)} (redeem {money(tile.redeemCost ?? 0)})
            </dd>
          </>
        )}
        {tile.mortgaged && (
          <>
            <dt>Mortgaged</dt>
            <dd className="money-neg">{tile.mortgageTurnsLeft} turn(s) left to redeem</dd>
          </>
        )}
        {tile.trap && (
          <>
            <dt>Trap</dt>
            <dd>
              {me && tile.trap.ownerId === me.id
                ? `Your ${TRAP_INFO[tile.trap.type]?.label} trap`
                : `Hidden trap by ${trapOwner?.name ?? '?'} - careful!`}
            </dd>
          </>
        )}
      </dl>

      {tile.rentTiers && (
        <table className="rent-table">
          <tbody>
            {tile.rentTiers.map((r, i) => (
              <tr key={i} className={tile.ownerId && tile.houses === i ? 'current' : ''}>
                <th scope="row">{RENT_LABELS[i]}</th>
                <td>{money(r)}</td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
      {tile.rentTiers && <p className="hint">Rent doubles on unbuilt cities when one player owns the whole colour group.</p>}

      {mine && canManage && (
        <div className="manage">
          {tile.type === 'PROPERTY' && (
            <>
              <button
                className="btn btn-sm"
                type="button"
                disabled={busy || !ownsGroup || tile.houses >= 5 || balance < (tile.houseCost ?? 0)}
                onClick={() => act({ type: 'BUILD_HOUSE', tileIndex: tile.index })}
                title={ownsGroup ? '' : 'Own the whole colour group (none mortgaged) first'}
              >
                {tile.houses === 4 ? 'Build hotel' : 'Build house'} ({money(tile.houseCost ?? 0)})
              </button>
              <button
                className="btn btn-sm"
                type="button"
                disabled={busy || tile.houses === 0}
                onClick={() => act({ type: 'SELL_HOUSE', tileIndex: tile.index })}
              >
                Sell building (+{money((tile.houseCost ?? 0) / 2)})
              </button>
            </>
          )}
          {!tile.mortgaged ? (
            <button
              className="btn btn-sm"
              type="button"
              disabled={busy || tile.houses > 0}
              onClick={() => act({ type: 'MORTGAGE', tileIndex: tile.index })}
            >
              Mortgage (+{money(tile.mortgageValue ?? 0)})
            </button>
          ) : (
            <button
              className="btn btn-sm"
              type="button"
              disabled={busy || balance < (tile.redeemCost ?? 0)}
              onClick={() => act({ type: 'REDEEM', tileIndex: tile.index })}
            >
              Redeem ({money(tile.redeemCost ?? 0)})
            </button>
          )}

          {!tile.trap && (
            <div className="trap-form">
              <span className="trap-form-title">Hide a trap ({money(game.rules.trapCost)})</span>
              <div className="segmented small">
                {(Object.keys(TRAP_INFO) as TrapType[]).map((t) => (
                  <button key={t} type="button" className={trapType === t ? 'selected' : ''} onClick={() => setTrapType(t)}>
                    {TRAP_INFO[t].label}
                  </button>
                ))}
              </div>
              <small className="hint">{TRAP_INFO[trapType].text}</small>
              <button
                className="btn btn-sm"
                type="button"
                disabled={busy || myActiveTrap || balance < game.rules.trapCost}
                onClick={() => act({ type: 'PLACE_TRAP', tileIndex: tile.index, trapType })}
              >
                {myActiveTrap ? 'You already have an active trap' : 'Place trap'}
              </button>
            </div>
          )}
        </div>
      )}
      {mine && !canManage && <p className="hint">You can manage this tile during your turn.</p>}
    </section>
  );
}
