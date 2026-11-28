import { useCallback, useEffect, useState } from 'react';
import Board from './Board';
import TurnControls from './TurnControls';
import PlayerList from './PlayerList';
import LogPanel from './LogPanel';
import TileDetails from './TileDetails';
import GameOver from './GameOver';
import { api, ApiError } from '../api';
import type { Session } from '../session';
import type { ActionRequest, GameView, RoomView } from '../types';

interface Props {
  room: RoomView;
  game: GameView;
  session: Session | null;
  onUpdate: (room: RoomView) => void;
}

function useWideLayout() {
  const query = '(min-width: 980px)';
  const [wide, setWide] = useState(() => window.matchMedia(query).matches);
  useEffect(() => {
    const mq = window.matchMedia(query);
    const listener = () => setWide(mq.matches);
    mq.addEventListener('change', listener);
    return () => mq.removeEventListener('change', listener);
  }, []);
  return wide;
}

export default function GameScreen({ room, game, session, onUpdate }: Props) {
  const wide = useWideLayout();
  const [selectedTile, setSelectedTile] = useState<number | null>(null);
  const [busy, setBusy] = useState(false);
  const [toast, setToast] = useState<string | null>(null);
  const [showGameOver, setShowGameOver] = useState(true);

  const me = game.players.find((p) => p.id === session?.playerId) ?? null;
  const myTurn = me !== null && me.id === game.currentPlayerId;
  const airplanePick = myTurn && game.phase === 'AWAITING_DECISION' && game.pending?.type === 'AIRPLANE';
  const canManage =
    myTurn &&
    (game.phase === 'WAITING_ROLL' ||
      game.phase === 'POST_ROLL' ||
      (game.phase === 'AWAITING_DECISION' && game.pending?.type === 'BUY'));

  useEffect(() => {
    if (!toast) return;
    const t = setTimeout(() => setToast(null), 3500);
    return () => clearTimeout(t);
  }, [toast]);

  const act = useCallback(
    async (action: ActionRequest) => {
      if (!session) return;
      setBusy(true);
      try {
        onUpdate(await api.act(room.id, session.secret, action));
      } catch (e) {
        setToast(e instanceof ApiError ? e.message : 'Cannot reach the server.');
      } finally {
        setBusy(false);
      }
    },
    [room.id, session, onUpdate],
  );

  function onTileClick(index: number) {
    if (airplanePick) {
      act({ type: 'CHOOSE_TILE', tileIndex: index });
      return;
    }
    setSelectedTile((cur) => (cur === index ? null : index));
  }

  const controls = <TurnControls game={game} me={me} busy={busy} act={act} />;
  const tile = selectedTile !== null ? game.tiles[selectedTile] : null;

  return (
    <main className="game-layout">
      <div className="board-column">
        <Board game={game} selectedTile={selectedTile} pickMode={airplanePick} onTileClick={onTileClick}>
          {wide ? controls : <span className="pixel-title board-logo">MONOPOLY</span>}
        </Board>
        {!wide && <div className="panel mobile-controls">{controls}</div>}
      </div>

      <aside className="sidebar">
        {!me && <p className="panel spectator">You are watching this game.</p>}
        {tile && (
          <TileDetails
            tile={tile}
            game={game}
            me={me}
            canManage={canManage}
            busy={busy}
            act={act}
            onClose={() => setSelectedTile(null)}
          />
        )}
        <PlayerList game={game} myId={me?.id ?? null} />
        <LogPanel game={game} />
      </aside>

      {toast && (
        <div className="toast" role="alert">
          {toast}
        </div>
      )}
      {game.phase === 'GAME_OVER' && showGameOver && <GameOver game={game} onClose={() => setShowGameOver(false)} />}
    </main>
  );
}
