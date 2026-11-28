import type { ActionRequest, BotMode, Difficulty, JoinResponse, RoomView } from './types';

export class ApiError extends Error {
  constructor(message: string, readonly status: number) {
    super(message);
  }
}

async function request<T>(path: string, init: RequestInit = {}, secret?: string): Promise<T> {
  const headers: Record<string, string> = { 'Content-Type': 'application/json' };
  if (secret) headers['X-Player-Secret'] = secret;
  const res = await fetch(path, { ...init, headers: { ...headers, ...(init.headers as Record<string, string>) } });
  if (!res.ok) {
    let message = `Request failed (${res.status})`;
    try {
      const body = await res.json();
      if (body?.error) message = body.error;
    } catch {
      /* not JSON */
    }
    throw new ApiError(message, res.status);
  }
  if (res.status === 204) return undefined as T;
  return (await res.json()) as T;
}

export interface CreateRoomInput {
  roomName: string;
  difficulty: Difficulty;
  humanPlayers: number;
  botMode: BotMode;
  playerName: string;
  tokenIndex: number;
}

export const api = {
  createRoom: (input: CreateRoomInput) =>
    request<JoinResponse>('/api/rooms', { method: 'POST', body: JSON.stringify(input) }),

  getRoom: (roomId: string) => request<RoomView>(`/api/rooms/${encodeURIComponent(roomId)}`),

  joinRoom: (roomId: string, playerName: string, tokenIndex: number) =>
    request<JoinResponse>(`/api/rooms/${encodeURIComponent(roomId)}/join`, {
      method: 'POST',
      body: JSON.stringify({ playerName, tokenIndex }),
    }),

  leaveRoom: (roomId: string, secret: string) =>
    request<void>(`/api/rooms/${encodeURIComponent(roomId)}/leave`, { method: 'POST' }, secret),

  startGame: (roomId: string, secret: string) =>
    request<RoomView>(`/api/rooms/${encodeURIComponent(roomId)}/start`, { method: 'POST' }, secret),

  chat: (roomId: string, secret: string, text: string) =>
    request<RoomView>(
      `/api/rooms/${encodeURIComponent(roomId)}/chat`,
      { method: 'POST', body: JSON.stringify({ text }) },
      secret,
    ),

  act: (roomId: string, secret: string, action: ActionRequest) =>
    request<RoomView>(
      `/api/rooms/${encodeURIComponent(roomId)}/actions`,
      { method: 'POST', body: JSON.stringify(action) },
      secret,
    ),
};
