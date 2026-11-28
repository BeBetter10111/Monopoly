import { Link } from 'react-router-dom';
import type { ReactNode } from 'react';

export default function Header({ children }: { children?: ReactNode }) {
  return (
    <header className="app-header">
      <Link to="/" className="brand">
        MONOPOLY
      </Link>
      <div className="header-extra">{children}</div>
    </header>
  );
}
