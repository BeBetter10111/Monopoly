import { Link, useLocation, useNavigate } from 'react-router-dom';
import type { ReactNode } from 'react';
import SoundControls from './SoundControls';
import { useAuth } from '../auth';

export default function Header({ children }: { children?: ReactNode }) {
  const { user, loading, logOut } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const onAuthPage = location.pathname === '/login' || location.pathname === '/signup';
  const next = encodeURIComponent(location.pathname + location.search);

  return (
    <header className="app-header">
      <Link to="/" className="brand" aria-label="Monopoly home">
        <img src="/img/token/token2.png" alt="" className="brand-icon" />
        MONOPOLY
      </Link>
      <div className="header-extra">
        {children}
        <SoundControls />
        {!loading &&
          (user ? (
            <div className="user-chip">
              <span className="user-name" title={`@${user.username}`}>
                👤 {user.displayName}
              </span>
              <button
                type="button"
                className="btn btn-sm btn-ghost"
                onClick={async () => {
                  await logOut();
                  navigate('/');
                }}
              >
                Log out
              </button>
            </div>
          ) : (
            !onAuthPage && (
              <Link to={`/login?next=${next}`} className="btn btn-sm">
                Log in
              </Link>
            )
          ))}
      </div>
    </header>
  );
}
