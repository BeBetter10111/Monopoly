import { useCallback, useEffect, useRef, useState } from 'react';
import Board from './Board';
import TurnControls from './TurnControls';
import PlayerList from './PlayerList';
import LogPanel from './LogPanel';
import TileDetails from './TileDetails';
import GameOver from './GameOver';
import TradeBanner from './TradeBanner';
import TradeDialog from './TradeDialog';
import ChatPanel from './ChatPanel';
import MyStatus from './MyStatus';
import EventNotices from './EventNotices';
import RulesDialog from './RulesDialog';
import { useGameSounds } from '../useGameSounds';
import { sfx } from '../audio';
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
  const [tradeOpen, setTradeOpen] = useState(false);
  const [rulesOpen, setRulesOpen] = useState(false);
  const mobileControlsRef = useRef<HTMLDivElement>(null);
  const [controlsVisible, setControlsVisible] = useState(true);

  const me = game.players.find((p) => p.id === session?.playerId) ?? null;
  useGameSounds(game, me?.id ?? null);
  const myTurn = me !== null && me.id === game.currentPlayerId;
  const airplanePick = myTurn && game.phase === 'AWAITING_DECISION' && game.pending?.type === 'AIRPLANE';
  const canManage =
    myTurn &&
    (game.phase === 'WAITING_ROLL' ||
      game.phase === 'POST_ROLL' ||
      (game.phase === 'AWAITING_DECISION' && game.pending?.type === 'BUY'));
  const canTrade = canManage && !game.trade && game.players.some((p) => p.id !== me?.id && !p.bankrupt);

  // On phones the controls sit below the board: offer a shortcut when it is your turn and they are off-screen.
  useEffect(() => {
    const el = mobileControlsRef.current;
    if (!el || wide) return;
    const observer = new IntersectionObserver(([entry]) => setControlsVisible(entry.isIntersecting), { threshold: 0.2 });
    observer.observe(el);
    return () => observer.disconnect();
  }, [wide]);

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
        sfx('error');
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

  const controls = (
    <TurnControls game={game} me={me} busy={busy} act={act} canTrade={canTrade} onTrade={() => setTradeOpen(true)} />
  );
  const tile = selectedTile !== null ? game.tiles[selectedTile] : null;

  return (
    <main className="game-layout">
      <div className="board-column">
        <Board game={game} selectedTile={selectedTile} pickMode={airplanePick} onTileClick={onTileClick}>
          {wide ? controls : <span className="pixel-title board-logo">MONOPOLY</span>}
        </Board>
        {!wide && (
          <div className="panel mobile-controls" ref={mobileControlsRef}>
            {controls}
          </div>
        )}
      </div>

      <aside className="sidebar">
        {!me && <p className="panel spectator">You are watching this game.</p>}
        {me?.bankrupt && game.phase !== 'GAME_OVER' && <p className="panel spectator">You are out of the game - watching.</p>}
        <TradeBanner game={game} me={me} busy={busy} act={act} />
        {me && !me.bankrupt && <MyStatus game={game} me={me} />}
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
        <ChatPanel room={room} session={session} onUpdate={onUpdate} />
        <LogPanel game={game} />
        <button className="btn btn-sm rules-btn" type="button" onClick={() => setRulesOpen(true)}>
          How to play
        </button>
        {me && !me.bankrupt && game.phase !== 'GAME_OVER' && (
          <button
            className="btn btn-ghost btn-sm leave-btn"
            type="button"
            disabled={busy}
            onClick={() => {
              if (window.confirm('Leave this game? Your tiles go back to the bank and you cannot come back.')) {
                act({ type: 'RESIGN' });
              }
            }}
          >
            Leave game
          </button>
        )}
      </aside>

      <EventNotices game={game} me={me} />
      {rulesOpen && <RulesDialog rules={game.rules} onClose={() => setRulesOpen(false)} />}
      {!wide && !controlsVisible && me && (myTurn || (game.phase === 'AUCTION' && game.auction?.participantIds.includes(me.id))) && (
        <button
          type="button"
          className="jump-to-controls"
          onClick={() => mobileControlsRef.current?.scrollIntoView({ behavior: 'smooth', block: 'center' })}
        >
          {game.phase === 'AUCTION' ? 'Auction - place your bid ↓' : 'Your turn ↓'}
        </button>
      )}
      {toast && (
        <div className="toast" role="alert">
          {toast}
        </div>
      )}
      {tradeOpen && me && canTrade && (
        <TradeDialog game={game} me={me} busy={busy} act={act} onClose={() => setTradeOpen(false)} />
      )}
      {game.phase === 'GAME_OVER' && showGameOver && <GameOver game={game} onClose={() => setShowGameOver(false)} />}
    </main>
  );
}
