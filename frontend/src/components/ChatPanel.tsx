import { useEffect, useRef, useState, type CSSProperties, type FormEvent } from 'react';
import { api, ApiError } from '../api';
import { PLAYER_COLORS } from '../boardMeta';
import type { Session } from '../session';
import type { RoomView } from '../types';

const MAX_LENGTH = 200;
const QUICK = ['👋', '👍', '😂', '😱', '🔥', 'GG'];

interface Props {
  room: RoomView;
  session: Session | null;
  onUpdate: (room: RoomView) => void;
}

/** Room chat, shown in the waiting room and next to the board. */
export default function ChatPanel({ room, session, onUpdate }: Props) {
  const [text, setText] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [sending, setSending] = useState(false);
  const listRef = useRef<HTMLOListElement>(null);
  const lastSeq = room.chat.length ? room.chat[room.chat.length - 1].seq : 0;
  const seated = session !== null && room.seats.some((s) => s.playerId === session.playerId);

  useEffect(() => {
    const el = listRef.current;
    if (el) el.scrollTop = el.scrollHeight;
  }, [lastSeq]);

  useEffect(() => {
    if (!error) return;
    const t = setTimeout(() => setError(null), 2500);
    return () => clearTimeout(t);
  }, [error]);

  // Same colour as on the board once the game runs; seat order in the lobby.
  const colorOf = (playerId: string) => {
    const inGame = room.game?.players.find((p) => p.id === playerId);
    const index = inGame ? inGame.colorIndex : room.seats.findIndex((s) => s.playerId === playerId);
    return index >= 0 ? PLAYER_COLORS[index % PLAYER_COLORS.length] : 'var(--muted)';
  };

  async function send(message: string) {
    const clean = message.trim();
    if (!session || !clean || sending) return;
    setSending(true);
    try {
      onUpdate(await api.chat(room.id, session.secret, clean));
      setText('');
    } catch (e) {
      setError(e instanceof ApiError ? e.message : 'Message not sent.');
    } finally {
      setSending(false);
    }
  }

  function submit(e: FormEvent) {
    e.preventDefault();
    send(text);
  }

  return (
    <section className="panel chat-panel" aria-label="Chat">
      <h2 className="panel-title">Chat</h2>
      <ol className="chat-list" ref={listRef} aria-live="polite">
        {room.chat.length === 0 && <li className="chat-empty">No messages yet. Say hi!</li>}
        {room.chat.map((m) => (
          <li key={m.seq} className={m.playerId === session?.playerId ? 'mine' : ''}>
            <span className="chat-name" style={{ '--pc': colorOf(m.playerId) } as CSSProperties}>
              {m.name}
            </span>
            <span className="chat-text">{m.text}</span>
            <time className="chat-time" dateTime={new Date(m.at).toISOString()}>
              {new Date(m.at).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })}
            </time>
          </li>
        ))}
      </ol>

      {seated ? (
        <>
          <div className="chat-quick" aria-label="Quick reactions">
            {QUICK.map((q) => (
              <button key={q} type="button" className="chat-quick-btn" disabled={sending} onClick={() => send(q)}>
                {q}
              </button>
            ))}
          </div>
          <form className="chat-form" onSubmit={submit}>
            <input
              value={text}
              onChange={(e) => setText(e.target.value.slice(0, MAX_LENGTH))}
              placeholder="Message"
              aria-label="Chat message"
              maxLength={MAX_LENGTH}
              enterKeyHint="send"
            />
            <button className="btn btn-sm btn-primary" type="submit" disabled={sending || !text.trim()}>
              Send
            </button>
          </form>
          {error && (
            <p className="chat-error" role="alert">
              {error}
            </p>
          )}
        </>
      ) : (
        <p className="hint">Only players in this room can chat.</p>
      )}
    </section>
  );
}
