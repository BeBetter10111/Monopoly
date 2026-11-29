import { FormEvent, useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import Header from '../components/Header';
import { useAuth } from '../auth';
import TokenPicker from '../components/TokenPicker';
import { api, ApiError } from '../api';
import { loadLastName, saveLastName, saveSession } from '../session';
import type { BotMode, Difficulty } from '../types';

const DIFFICULTIES: { value: Difficulty; title: string; text: string }[] = [
  { value: 'EASY', title: 'Easy', text: '$1,500 each · $50 bail · 3 turns to repay debt · 50 rounds' },
  { value: 'HARD', title: 'Hard', text: '$1,000 each · $100 bail · stronger traps · Swap cards · 40 rounds' },
];

const BOT_MODES: { value: BotMode; title: string }[] = [
  { value: 'AGGRESSIVE', title: 'Aggressive bots' },
  { value: 'CONSERVATIVE', title: 'Conservative bots' },
  { value: 'NONE', title: 'No bots' },
];

export default function CreateRoomPage() {
  const navigate = useNavigate();
  const [roomName, setRoomName] = useState('');
  const [difficulty, setDifficulty] = useState<Difficulty>('EASY');
  const [humanPlayers, setHumanPlayers] = useState(2);
  const [botMode, setBotMode] = useState<BotMode>('AGGRESSIVE');
  const { user } = useAuth();
  const [playerName, setPlayerName] = useState(loadLastName());
  // Logged-in players play under their account name (they can still change it for this game).
  useEffect(() => {
    if (user && !playerName) setPlayerName(user.displayName);
  }, [user]); // eslint-disable-line react-hooks/exhaustive-deps
  const [tokenIndex, setTokenIndex] = useState(0);
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const effectiveBotMode: BotMode = humanPlayers === 4 ? 'NONE' : botMode;
  const totalPlayers = effectiveBotMode === 'NONE' ? humanPlayers : 4;

  async function submit(e: FormEvent) {
    e.preventDefault();
    setError(null);
    if (effectiveBotMode === 'NONE' && humanPlayers < 2) {
      setError('Playing alone needs bots.');
      return;
    }
    setBusy(true);
    try {
      const res = await api.createRoom({
        roomName: roomName.trim() || `${playerName.trim()}'s room`,
        difficulty,
        humanPlayers,
        botMode: effectiveBotMode,
        playerName: playerName.trim(),
        tokenIndex,
      });
      saveLastName(playerName.trim());
      saveSession(res.roomId, { playerId: res.playerId, secret: res.secret });
      navigate(`/room/${res.roomId}`);
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Cannot reach the server.');
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="page">
      <Header />
      <main className="form-page">
        <form className="card form" onSubmit={submit}>
          <h1>Create a room</h1>

          <label className="field">
            <span>Room name</span>
            <input value={roomName} onChange={(e) => setRoomName(e.target.value)} maxLength={24} placeholder="Friday night" />
          </label>

          <fieldset className="field">
            <legend>Difficulty</legend>
            <div className="choice-grid two">
              {DIFFICULTIES.map((d) => (
                <button
                  key={d.value}
                  type="button"
                  className={`choice${difficulty === d.value ? ' selected' : ''}`}
                  aria-pressed={difficulty === d.value}
                  onClick={() => setDifficulty(d.value)}
                >
                  <strong>{d.title}</strong>
                  <small>{d.text}</small>
                </button>
              ))}
            </div>
          </fieldset>

          <fieldset className="field">
            <legend>Human players</legend>
            <div className="segmented">
              {[1, 2, 3, 4].map((n) => (
                <button
                  key={n}
                  type="button"
                  className={humanPlayers === n ? 'selected' : ''}
                  aria-pressed={humanPlayers === n}
                  onClick={() => setHumanPlayers(n)}
                >
                  {n}
                </button>
              ))}
            </div>
          </fieldset>

          <fieldset className="field" disabled={humanPlayers === 4}>
            <legend>Empty seats</legend>
            <div className="segmented">
              {BOT_MODES.map((b) => (
                <button
                  key={b.value}
                  type="button"
                  className={effectiveBotMode === b.value ? 'selected' : ''}
                  aria-pressed={effectiveBotMode === b.value}
                  onClick={() => setBotMode(b.value)}
                >
                  {b.title}
                </button>
              ))}
            </div>
            <small className="hint">
              {totalPlayers} players at the table
              {effectiveBotMode !== 'NONE' && humanPlayers < 4 ? ` · seats nobody takes are filled by bots` : ''}
            </small>
          </fieldset>

          <label className="field">
            <span>Your name</span>
            <input value={playerName} onChange={(e) => setPlayerName(e.target.value)} maxLength={16} required placeholder="Ann" />
          </label>

          <div className="field">
            <span>Your token</span>
            <TokenPicker value={tokenIndex} onChange={setTokenIndex} />
          </div>

          {!user && (
            <p className="hint">
              Playing as a guest. <Link to="/login?next=/create">Log in</Link> to save your wins and continue on any device.
            </p>
          )}

          {error && <p className="form-error" role="alert">{error}</p>}

          <button className="btn btn-primary btn-lg" type="submit" disabled={busy || !playerName.trim()}>
            {busy ? 'Creating…' : 'Create room'}
          </button>
        </form>
      </main>
    </div>
  );
}
