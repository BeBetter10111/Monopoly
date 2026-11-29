import { createContext, useCallback, useContext, useEffect, useMemo, useState, type ReactNode } from 'react';
import { api, ApiError } from './api';
import { getAuthToken, setAuthToken } from './authStore';
import { saveLastName } from './session';
import type { UserView } from './types';

interface AuthState {
  user: UserView | null;
  /** true while checking a saved login on page load */
  loading: boolean;
  logIn: (username: string, password: string) => Promise<void>;
  signUp: (username: string, password: string, displayName: string) => Promise<void>;
  logOut: () => Promise<void>;
  refresh: () => Promise<void>;
}

const AuthContext = createContext<AuthState | null>(null);

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<UserView | null>(null);
  const [loading, setLoading] = useState(() => getAuthToken() !== null);

  const refresh = useCallback(async () => {
    if (!getAuthToken()) {
      setUser(null);
      setLoading(false);
      return;
    }
    try {
      setUser(await api.me());
    } catch (e) {
      if (e instanceof ApiError && e.status === 401) setAuthToken(null); // expired: forget it
      setUser(null);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    refresh();
  }, [refresh]);

  const logIn = useCallback(async (username: string, password: string) => {
    const res = await api.logIn(username, password);
    setAuthToken(res.token);
    saveLastName(res.user.displayName);
    setUser(res.user);
  }, []);

  const signUp = useCallback(async (username: string, password: string, displayName: string) => {
    const res = await api.signUp(username, password, displayName);
    setAuthToken(res.token);
    saveLastName(res.user.displayName);
    setUser(res.user);
  }, []);

  const logOut = useCallback(async () => {
    try {
      await api.logOut();
    } catch {
      /* already logged out on the server */
    }
    setAuthToken(null);
    setUser(null);
  }, []);

  const value = useMemo(() => ({ user, loading, logIn, signUp, logOut, refresh }), [user, loading, logIn, signUp, logOut, refresh]);
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth(): AuthState {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used inside <AuthProvider>');
  return ctx;
}
