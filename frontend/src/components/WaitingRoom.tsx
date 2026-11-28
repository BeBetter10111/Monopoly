import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { api, ApiError } from '../api';
import { TOKEN_IMAGES, money } from '../boardMeta';
import { clearSession, type Session } from '../session';
import ChatPanel from './ChatPanel';
import type { RoomView } from '../types';

interface Props {
  room: RoomView;
  session: Session | null;
  onUpdate: (room: RoomView) => void;
}

export default function WaitingRoom({ room, session, onUpdate }: Props) {
  const navigate = useNavigate();
  const [error, setError] = useState<string | null>(null);
  const [copied, setCopied] = useState(false);
  const [busy, setBusy] = useState(false);

  const me = room.seats.find((s) => s.playerId === session?.playerId);
  const isHost = me?.host ?? false;
  const humans = room.seats.filter((s) => !s.bot);
  const botSeats = room.botMode === 'NONE' ? 0 : 4 - room.humanSeats;
  const shareUrl = `${window.location.origin}/join/${room.id}`;
  const canStart = humans.length + (room.botMode === 'NONE' ? 0 : 4 - humans.length) >= 2;

  async function copyLink() {
    try {
      await navigator.clipboard.writeText(shareUrl);
      setCopied(true);
      setTimeout(() => setCopied(false), 1500);
    } catch {
      setError('Copy failed - share the code instead.');
    }
  }

  async function start() {
    if (!session) return;
    setBusy(true);
    setError(null);
    try {
      onUpdate(await api.startGame(room.id, session.secret));
    } catch (e) {
      setError(e instanceof ApiError ? e.message : 'Cannot reach the server.');
    } finally {
      setBusy(false);
    }
  }

  async function leave() {
    if (session) {
      try {
        await api.leaveRoom(room.id, session.secret);
      } catch {
        /* leaving anyway */
      }
      clearSession(room.id);
    }
    navigate('/');
  }

  const seats = Array.from({ length: room.humanSeats + botSeats }, (_, i) => {
    if (i < humans.length) return { kind: 'human' as const, seat: humans[i] };
    if (i < room.humanSeats) return { kind: 'open' as const };
    return { kind: 'bot' as const };
  });

  return (
    <main className="waiting">
      <section className="card waiting-card">
        <p className="eyebrow">Waiting room</p>
        <h1>{room.name}</h1>
        <div className="room-facts">
          <span>
            Difficulty <strong>{room.difficulty === 'EASY' ? 'Easy' : 'Hard'}</strong>
          </span>
          <span>
            Initial capital <strong className="money-pos">{money(room.initialCapital)}</strong>
          </span>
        </div>

        <div className="share">
          <div>
            <span className="share-label">Room code</span>
            <span className="room-code">{room.id}</span>
          </div>
          <button className="btn" type="button" onClick={copyLink}>
            {copied ? 'Link copied!' : 'Copy invite link'}
          </button>
        </div>

        <ul className="seat-grid">
          {seats.map((s, i) => (
            <li key={i} className={`seat seat-${s.kind}`}>
              <span className="seat-no">Seat {i + 1}</span>
              {s.kind === 'human' ? (
                <>
                  <img src={TOKEN_IMAGES[s.seat.tokenIndex]} alt="" className="seat-token" />
                  <span className="seat-name">
                    {s.seat.name}
                    {s.seat.host && <em> · host</em>}
                    {s.seat.playerId === session?.playerId && <em> · you</em>}
                  </span>
                </>
              ) : s.kind === 'open' ? (
                <>
                  <span className="seat-token placeholder">?</span>
                  <span className="seat-name muted">
                    Waiting…{room.botMode !== 'NONE' ? ' (a bot if empty)' : ''}
                  </span>
                </>
              ) : (
                <>
                  <span className="seat-token placeholder">🤖</span>
                  <span className="seat-name muted">
                    {room.botMode === 'AGGRESSIVE' ? 'Aggressive' : 'Conservative'} bot
                  </span>
                </>
              )}
            </li>
          ))}
        </ul>

        {error && <p className="form-error" role="alert">{error}</p>}

        <div className="waiting-actions">
          {!session && (
            <Link className="btn btn-primary" to={`/join/${room.id}`}>
              Take a seat
            </Link>
          )}
          {isHost && (
            <button className="btn btn-primary btn-lg" type="button" onClick={start} disabled={busy || !canStart}>
              {busy ? 'Starting…' : 'Start game'}
            </button>
          )}
          {session && !isHost && <p className="muted">Waiting for the host to start…</p>}
          <button className="btn btn-ghost" type="button" onClick={leave}>
            {isHost ? 'Close room' : 'Leave'}
          </button>
        </div>
      </section>
      <div className="waiting-chat">
        <ChatPanel room={room} session={session} onUpdate={onUpdate} />
      </div>
    </main>
  );
}
