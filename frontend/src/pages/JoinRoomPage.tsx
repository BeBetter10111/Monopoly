import { FormEvent, useEffect, useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import Header from '../components/Header';
import { useAuth } from '../auth';
import TokenPicker from '../components/TokenPicker';
import { api, ApiError } from '../api';
import { loadLastName, loadSession, saveLastName, saveSession } from '../session';
import type { RoomView } from '../types';

export default function JoinRoomPage() {
  const params = useParams();
  const navigate = useNavigate();
  const [code, setCode] = useState((params.code ?? '').toUpperCase());
  const { user } = useAuth();
  const [playerName, setPlayerName] = useState(loadLastName());
  // Logged-in players play under their account name (they can still change it for this game).
  useEffect(() => {
    if (user && !playerName) setPlayerName(user.displayName);
  }, [user]); // eslint-disable-line react-hooks/exhaustive-deps
  const [tokenIndex, setTokenIndex] = useState(0);
  const [room, setRoom] = useState<RoomView | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  // Look the room up once a full code is typed, to show its name and the tokens already taken.
  useEffect(() => {
    setRoom(null);
    if (code.length !== 6) return;
    if (loadSession(code)) {
      navigate(`/room/${code}`, { replace: true });
      return;
    }
    let cancelled = false;
    api
      .getRoom(code)
      .then((r) => {
        if (cancelled) return;
        setRoom(r);
        setError(null);
        const taken = r.seats.map((s) => s.tokenIndex);
        setTokenIndex((current) => (taken.includes(current) ? [0, 1, 2, 3, 4].find((i) => !taken.includes(i)) ?? 0 : current));
      })
      .catch((e) => !cancelled && setError(e instanceof ApiError ? e.message : 'Cannot reach the server.'));
    return () => {
      cancelled = true;
    };
  }, [code, navigate]);

  async function submit(e: FormEvent) {
    e.preventDefault();
    setBusy(true);
    setError(null);
    try {
      const res = await api.joinRoom(code, playerName.trim(), tokenIndex);
      saveLastName(playerName.trim());
      saveSession(res.roomId, { playerId: res.playerId, secret: res.secret });
      navigate(`/room/${res.roomId}`);
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Cannot reach the server.');
    } finally {
      setBusy(false);
    }
  }

  const taken = room?.seats.map((s) => s.tokenIndex) ?? [];
  const closed = room && room.status !== 'WAITING';

  return (
    <div className="page">
      <Header />
      <main className="form-page">
        <form className="card form" onSubmit={submit}>
          <h1>Join a room</h1>

          <label className="field">
            <span>Room code</span>
            <input
              className="code-input"
              value={code}
              onChange={(e) => setCode(e.target.value.toUpperCase().replace(/[^A-Z0-9]/g, '').slice(0, 6))}
              placeholder="ABC123"
              autoCapitalize="characters"
              required
            />
          </label>

          {room && (
            <p className="room-preview">
              <strong>{room.name}</strong> · {room.difficulty === 'EASY' ? 'Easy' : 'Hard'} ·{' '}
              {room.seats.filter((s) => !s.bot).length}/{room.humanSeats} players
            </p>
          )}

          <label className="field">
            <span>Your name</span>
            <input value={playerName} onChange={(e) => setPlayerName(e.target.value)} maxLength={16} required />
          </label>

          <div className="field">
            <span>Your token</span>
            <TokenPicker value={tokenIndex} onChange={setTokenIndex} taken={taken} />
          </div>

          {closed && (
            <p className="form-error">
              This game has already started.{' '}
              <button type="button" className="link" onClick={() => navigate(`/room/${code}`)}>
                Watch it
              </button>
            </p>
          )}
          {error && <p className="form-error" role="alert">{error}</p>}

          <button
            className="btn btn-primary btn-lg"
            type="submit"
            disabled={busy || code.length !== 6 || !playerName.trim() || !!closed}
          >
            {busy ? 'Joining…' : 'Join'}
          </button>
        </form>
      </main>
    </div>
  );
}
