import { FormEvent, useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import Header from '../components/Header';
import { ApiError } from '../api';
import { useAuth } from '../auth';
import { sfx } from '../audio';

/** Login and sign-up share one page; `mode` picks which form is shown. */
export default function AuthPage({ mode }: { mode: 'login' | 'signup' }) {
  const { logIn, signUp } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const next = new URLSearchParams(location.search).get('next') || '/';
  const [username, setUsername] = useState('');
  const [displayName, setDisplayName] = useState('');
  const [password, setPassword] = useState('');
  const [confirm, setConfirm] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const signup = mode === 'signup';

  const usernameOk = /^[a-zA-Z0-9_]{3,20}$/.test(username.trim());
  const passwordOk = password.length >= 6;
  const confirmOk = !signup || password === confirm;

  async function submit(e: FormEvent) {
    e.preventDefault();
    setError(null);
    if (signup && !usernameOk) return setError('Username: 3-20 letters, numbers or _.');
    if (signup && !passwordOk) return setError('Password: at least 6 characters.');
    if (!confirmOk) return setError('The two passwords are different.');
    setBusy(true);
    try {
      if (signup) await signUp(username.trim(), password, displayName.trim());
      else await logIn(username.trim(), password);
      sfx('coin');
      navigate(next.startsWith('/') ? next : '/');
    } catch (err) {
      sfx('error');
      setError(err instanceof ApiError ? err.message : 'Cannot reach the server.');
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="page page-auth">
      <Header />
      <main className="auth-page">
        <form className="card auth-card" onSubmit={submit} noValidate>
          <div className="auth-tabs" role="tablist">
            <Link to={`/login${location.search}`} role="tab" aria-selected={!signup} className={!signup ? 'active' : ''}>
              Log in
            </Link>
            <Link to={`/signup${location.search}`} role="tab" aria-selected={signup} className={signup ? 'active' : ''}>
              Sign up
            </Link>
          </div>

          <h1 className="pixel-title auth-title">{signup ? 'New player' : 'Welcome back'}</h1>
          <p className="muted auth-sub">
            {signup ? 'Create an account to keep your wins and continue games on any device.' : 'Log in to track your wins.'}
          </p>

          <label className="field">
            <span>Username</span>
            <input
              value={username}
              onChange={(e) => setUsername(e.target.value.slice(0, 20))}
              autoComplete="username"
              autoCapitalize="none"
              spellCheck={false}
              placeholder="ann_99"
              required
            />
            {signup && username && !usernameOk && <small className="field-error">3-20 letters, numbers or _</small>}
          </label>

          {signup && (
            <label className="field">
              <span>Name at the table</span>
              <input
                value={displayName}
                onChange={(e) => setDisplayName(e.target.value.slice(0, 16))}
                placeholder={username || 'Ann'}
                autoComplete="nickname"
              />
            </label>
          )}

          <label className="field">
            <span>Password</span>
            <div className="password-row">
              <input
                type={showPassword ? 'text' : 'password'}
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                autoComplete={signup ? 'new-password' : 'current-password'}
                required
              />
              <button type="button" className="btn btn-sm" onClick={() => setShowPassword((v) => !v)}>
                {showPassword ? 'Hide' : 'Show'}
              </button>
            </div>
            {signup && password && !passwordOk && <small className="field-error">At least 6 characters</small>}
          </label>

          {signup && (
            <label className="field">
              <span>Repeat password</span>
              <input
                type={showPassword ? 'text' : 'password'}
                value={confirm}
                onChange={(e) => setConfirm(e.target.value)}
                autoComplete="new-password"
                required
              />
              {confirm && !confirmOk && <small className="field-error">Passwords are different</small>}
            </label>
          )}

          {error && (
            <p className="form-error" role="alert">
              {error}
            </p>
          )}

          <button className="btn btn-game btn-lg" type="submit" disabled={busy || !username || !password}>
            {busy ? 'Please wait...' : signup ? 'Create account' : 'Log in'}
          </button>

          <p className="auth-alt">
            {signup ? (
              <>
                Already have an account? <Link to={`/login${location.search}`}>Log in</Link>
              </>
            ) : (
              <>
                New here? <Link to={`/signup${location.search}`}>Create an account</Link>
              </>
            )}
            <br />
            <Link to="/" className="muted">
              or keep playing as a guest
            </Link>
          </p>
        </form>
      </main>
    </div>
  );
}
