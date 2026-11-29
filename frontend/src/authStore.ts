// Login token storage (kept separate from React so api.ts can read it).
const KEY = 'monopoly.auth.token';

export function getAuthToken(): string | null {
  try {
    return localStorage.getItem(KEY);
  } catch {
    return null;
  }
}

export function setAuthToken(token: string | null): void {
  try {
    if (token) localStorage.setItem(KEY, token);
    else localStorage.removeItem(KEY);
  } catch {
    /* private mode: stays logged in until the tab closes */
  }
}
