import { useParams, Link } from 'react-router-dom';
import Header from '../components/Header';
import WaitingRoom from '../components/WaitingRoom';
import GameScreen from '../components/GameScreen';
import { useRoom } from '../useRoom';
import { loadSession } from '../session';

export default function RoomPage() {
  const code = (useParams().code ?? '').toUpperCase();
  const { room, error, connection, accept } = useRoom(code);
  const session = loadSession(code);

  const status = (
    <span className={`conn conn-${connection}`} title={`Connection: ${connection}`}>
      {connection === 'live' ? 'Live' : connection === 'connecting' ? 'Connecting…' : 'Reconnecting…'}
    </span>
  );

  if (!room) {
    return (
      <div className="page">
        <Header>{status}</Header>
        <main className="center-message">
          {error ? (
            <div className="card">
              <p>{error}</p>
              <Link to="/" className="btn">
                Back home
              </Link>
            </div>
          ) : (
            <p>Loading room…</p>
          )}
        </main>
      </div>
    );
  }

  if (room.status === 'WAITING' || !room.game) {
    return (
      <div className="page">
        <Header>{status}</Header>
        <WaitingRoom room={room} session={session} onUpdate={accept} />
      </div>
    );
  }

  return (
    <div className="page page-game">
      <Header>
        <span className="room-chip">
          {room.name} · {room.id}
        </span>
        {status}
      </Header>
      <GameScreen room={room} game={room.game} session={session} onUpdate={accept} />
    </div>
  );
}
