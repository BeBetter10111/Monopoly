import type { ReactNode } from 'react';
import Tile from './Tile';
import { gridPosition } from '../boardMeta';
import type { GameView } from '../types';

interface Props {
  game: GameView;
  selectedTile: number | null;
  pickMode: boolean;
  onTileClick: (index: number) => void;
  children?: ReactNode;
}

export default function Board({ game, selectedTile, pickMode, onTileClick, children }: Props) {
  const colorOf = (playerId: string | null) => game.players.find((p) => p.id === playerId)?.colorIndex ?? null;

  return (
    <div className="board-wrap">
      <div className={`board${pickMode ? ' pick-mode' : ''}`}>
        {game.tiles.map((tile) => {
          const { row, col, side } = gridPosition(tile.index);
          const here = game.players.filter((p) => !p.bankrupt && p.position === tile.index);
          return (
            <Tile
              key={tile.index}
              tile={tile}
              side={side}
              style={{ gridRow: row, gridColumn: col }}
              players={here}
              currentPlayerId={game.currentPlayerId}
              ownerColor={colorOf(tile.ownerId)}
              trapColor={tile.trap ? colorOf(tile.trap.ownerId) : null}
              selected={selectedTile === tile.index}
              onClick={() => onTileClick(tile.index)}
            />
          );
        })}
        <div className="board-center">{children}</div>
      </div>
    </div>
  );
}
