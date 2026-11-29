import { useEffect, useState } from 'react';
import { useParams, Link } from 'react-router-dom';
import Header from '../components/Header';
import WaitingRoom from '../components/WaitingRoom';
import GameScreen from '../components/GameScreen';
import { useRoom } from '../useRoom';
import { loadSession, saveSession } from '../session';
import { useAuth } from '../auth';
import { api } from '../api';

export default function RoomPage() {
  const code = (useParams().code ?? '').toUpperCase();
  const { room, error, connection, accept } = useRoom(code);
  const { user } = useAuth();
  const [sessionVersion, setSessionVersion] = useState(0);
  const session = loadSession(code);

  // A logged-in player without a local seat (other device, cleared browser) gets their seat back.
  const hasRegisteredSeat = room?.seats.some((s) => s.registered) ?? false;
  useEffect(() => {
    if (session || !user || !hasRegisteredSeat) return;
    let cancelled = false;
    api
      .rejoin(code)
      .then((res) => {
        if (cancelled) return;
        saveSession(res.roomId, { playerId: res.playerId, secret: res.secret });
        setSessionVersion((v) => v + 1);
      })
      .catch(() => undefined); // not our room: stay a spectator
    return () => {
      cancelled = true;
    };
  }, [code, user, session, hasRegisteredSeat, sessionVersion]);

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
