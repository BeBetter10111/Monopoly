// The secret proves which seat is ours. It is stored per room in this browser only.

export interface Session {
  playerId: string;
  secret: string;
}

const key = (roomId: string) => `monopoly.session.${roomId.toUpperCase()}`;

export function loadSession(roomId: string): Session | null {
  try {
    const raw = localStorage.getItem(key(roomId));
    return raw ? (JSON.parse(raw) as Session) : null;
  } catch {
    return null;
  }
}

export function saveSession(roomId: string, session: Session): void {
  try {
    localStorage.setItem(key(roomId), JSON.stringify(session));
  } catch {
    /* private mode: the game still works until the tab is closed */
  }
}

export function clearSession(roomId: string): void {
  try {
    localStorage.removeItem(key(roomId));
  } catch {
    /* ignore */
  }
}

export function loadLastName(): string {
  try {
    return localStorage.getItem('monopoly.name') ?? '';
  } catch {
    return '';
  }
}

export function saveLastName(name: string): void {
  try {
    localStorage.setItem('monopoly.name', name);
  } catch {
    /* ignore */
  }
}
