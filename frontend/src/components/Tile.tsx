import type { CSSProperties } from 'react';
import { GROUP_COLORS, PLAYER_COLORS, TOKEN_IMAGES, tileIcon, type Side } from '../boardMeta';
import type { PlayerView, TileView } from '../types';

interface Props {
  tile: TileView;
  side: Side;
  style: CSSProperties;
  players: PlayerView[];
  currentPlayerId: string;
  ownerColor: number | null;
  trapColor: number | null;
  selected: boolean;
  onClick: () => void;
}

export default function Tile({ tile, side, style, players, currentPlayerId, ownerColor, trapColor, selected, onClick }: Props) {
  const icon = tileIcon(tile);
  const isCorner = side === 'corner';
  const owner = ownerColor !== null ? PLAYER_COLORS[ownerColor] : null;

  const label =
    tile.name +
    (tile.price ? `, price $${tile.price}` : '') +
    (tile.taxAmount ? `, tax $${tile.taxAmount}` : '') +
    (tile.mortgaged ? ', mortgaged' : '') +
    (players.length ? `, players here: ${players.map((p) => p.name).join(', ')}` : '');

  const classes = [
    'tile',
    `tile-${side}`,
    `tile-type-${tile.type.toLowerCase()}`,
    selected ? 'selected' : '',
    tile.mortgaged ? 'mortgaged' : '',
    owner ? 'owned' : '',
  ]
    .filter(Boolean)
    .join(' ');

  return (
    <button
      type="button"
      className={classes}
      style={{ ...style, ...(owner ? ({ '--owner': owner } as CSSProperties) : {}) }}
      onClick={onClick}
      aria-label={label}
      title={tile.name}
    >
      {tile.colorGroup && <span className="tile-band" style={{ background: GROUP_COLORS[tile.colorGroup] }} />}

      <span className="tile-body">
        {tile.type === 'GO' ? (
          <span className="go-mark">
            <span className="go-text">GO</span>
            <span className="go-arrow" aria-hidden>
              {'←'}
            </span>
          </span>
        ) : (
          <>
            {!isCorner && <span className="tile-name">{tile.name}</span>}
            {icon && <img className="tile-icon" src={icon} alt="" />}
            {tile.houses > 0 && (
              <span className="tile-houses" aria-label={tile.houses === 5 ? 'hotel' : `${tile.houses} houses`}>
                {tile.houses === 5 ? (
                  <img src="/img/Castle.png" alt="" />
                ) : (
                  Array.from({ length: tile.houses }, (_, i) => <img key={i} src="/img/House.png" alt="" />)
                )}
              </span>
            )}
            {tile.price !== null && !tile.ownerId && <span className="tile-price">${tile.price}</span>}
            {tile.taxAmount !== null && <span className="tile-price">${tile.taxAmount}</span>}
          </>
        )}
      </span>

      {tile.mortgaged && <span className="mortgage-badge">M</span>}
      {tile.trap && (
        <span className="trap-badge" style={{ background: trapColor !== null ? PLAYER_COLORS[trapColor] : undefined }} title="Trap">
          !
        </span>
      )}

      {players.length > 0 && (
        <span className="tile-tokens">
          {players.map((p) => (
            <img
              key={p.id}
              src={TOKEN_IMAGES[p.tokenIndex]}
              alt=""
              className={`token${p.id === currentPlayerId ? ' active' : ''}${p.inJail ? ' jailed' : ''}${p.frozenTurns > 0 ? ' frozen' : ''}`}
              style={{ '--ring': PLAYER_COLORS[p.colorIndex] } as CSSProperties}
            />
          ))}
        </span>
      )}
    </button>
  );
}
