import { useCallback, useEffect, useRef, useState } from 'react';
import { Client } from '@stomp/stompjs';
import { api, ApiError } from './api';
import type { RoomView } from './types';

export type Connection = 'connecting' | 'live' | 'offline';

/**
 * Loads a room and keeps it up to date through the STOMP topic /topic/rooms/{id}.
 * Every message is a full snapshot; older versions are ignored.
 */
export function useRoom(roomId: string) {
  const [room, setRoom] = useState<RoomView | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [connection, setConnection] = useState<Connection>('connecting');
  const versionRef = useRef(-1);

  const accept = useCallback((next: RoomView) => {
    if (next.version >= versionRef.current) {
      versionRef.current = next.version;
      setRoom(next);
    }
  }, []);

  const refresh = useCallback(async () => {
    try {
      accept(await api.getRoom(roomId));
      setError(null);
    } catch (e) {
      setError(e instanceof ApiError ? e.message : 'Cannot reach the server.');
    }
  }, [roomId, accept]);

  useEffect(() => {
    versionRef.current = -1;
    setRoom(null);
    refresh();

    const protocol = window.location.protocol === 'https:' ? 'wss' : 'ws';
    const client = new Client({
      brokerURL: `${protocol}://${window.location.host}/ws`,
      reconnectDelay: 2000,
      heartbeatIncoming: 10000,
      heartbeatOutgoing: 10000,
    });
    client.onConnect = () => {
      setConnection('live');
      client.subscribe(`/topic/rooms/${roomId.toUpperCase()}`, (msg) => {
        try {
          accept(JSON.parse(msg.body) as RoomView);
        } catch {
          /* ignore malformed frame */
        }
      });
      // Catch up on anything missed while disconnected.
      refresh();
    };
    client.onWebSocketClose = () => setConnection('offline');
    client.onStompError = () => setConnection('offline');
    client.activate();

    return () => {
      client.deactivate();
    };
  }, [roomId, refresh, accept]);

  return { room, error, connection, accept, refresh };
}
