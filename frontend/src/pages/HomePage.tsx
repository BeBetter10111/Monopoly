import { useEffect, useState, type CSSProperties } from 'react';
import { Link } from 'react-router-dom';
import Header from '../components/Header';
import { useAuth } from '../auth';
import { getSoundPrefs, onSoundPrefsChange, setMusicEnabled, sfx } from '../audio';
import { GROUP_COLORS, TOKEN_IMAGES } from '../boardMeta';

const FEATURES: { color: string; ink?: string; icon: string; title: string; text: string }[] = [
  { color: GROUP_COLORS.Red, icon: '🪤', title: 'Hidden traps', text: 'Ice, Spring or Swap: hide one on your city and wait.' },
  { color: GROUP_COLORS.Yellow, ink: '#3d2a05', icon: '🔨', title: 'Secret auctions', text: 'Skip a city and everyone bids once, blind.' },
  { color: GROUP_COLORS.Green, icon: '🤝', title: 'Trading', text: 'Swap cities and cash to finish your colour set.' },
  { color: GROUP_COLORS.Purple, icon: '🃏', title: 'Wild cards', text: 'Freeze, jail, swap or downgrade your rivals.' },
  { color: GROUP_COLORS.LightBlue, ink: '#1f3550', icon: '🤖', title: 'Smart bots', text: 'Aggressive or careful bots fill empty seats.' },
  { color: GROUP_COLORS.DarkBlue, icon: '💬', title: 'Live chat', text: 'Trash-talk with quick reactions while you play.' },
];

const STEPS = [
  { img: '/img/Dice/5.png', title: 'Roll', text: 'Throw the dice and travel the world.' },
  { img: '/img/House.png', title: 'Buy & build', text: 'Collect a colour set, add houses and hotels.' },
  { img: '/img/chanceField.png', title: 'Play dirty', text: 'Traps, cards and auctions keep everyone on edge.' },
  { img: '/img/bankkruptcy.png', title: 'Win', text: 'Be the last one standing, or the richest.' },
];

export default function HomePage() {
  const { user } = useAuth();
  const [music, setMusic] = useState(getSoundPrefs().music);
  useEffect(() => onSoundPrefsChange((p) => setMusic(p.music)), []);
  const winRate = user && user.gamesPlayed > 0 ? Math.round((user.wins / user.gamesPlayed) * 100) : 0;

  return (
    <div className="page home-game">
      <Header />

      <section className="hero-arcade">
        <div className="hero-bg" aria-hidden />
        <div className="hero-inner">
          <div className="hero-copy">
            <span className="ribbon">World edition · online</span>
            <h1 className="mega-title" aria-label="Monopoly">
              {'MONOPOLY'.split('').map((ch, i) => (
                <span key={i} style={{ animationDelay: `${i * 0.08}s` }}>
                  {ch}
                </span>
              ))}
            </h1>
            <p className="hero-tagline">Roll. Buy the world. Bankrupt your friends.</p>

            <div className="hero-cta">
              <Link to="/create" className="btn btn-game btn-xl" onClick={() => sfx('coin')}>
                ▶ Play now
              </Link>
              <Link to="/join" className="btn btn-game btn-game-alt btn-xl" onClick={() => sfx('click')}>
                Join with code
              </Link>
            </div>

            <button
              type="button"
              className={`music-pill${music ? ' on' : ''}`}
              onClick={() => setMusicEnabled(!music)}
              aria-pressed={music}
            >
              <span className="eq" aria-hidden>
                <i />
                <i />
                <i />
              </span>
              {music ? 'Music on - tap to mute' : 'Turn on the music'}
            </button>
          </div>

          <div className="hero-stage" aria-hidden>
            <div className="table-board">
              <img src="/img/BoardGame.png" alt="" />
            </div>
            <img className="float-die d1" src="/img/Dice/6.png" alt="" />
            <img className="float-die d2" src="/img/Dice/3.png" alt="" />
            {TOKEN_IMAGES.slice(0, 4).map((src, i) => (
              <img key={src} className={`hop-token t${i}`} src={src} alt="" style={{ '--i': i } as CSSProperties} />
            ))}
          </div>
        </div>
      </section>

      <main className="home-sections">
        <section className="player-card card">
          {user ? (
            <>
              <img src="/img/ImageProfile.png" alt="" className="avatar" />
              <div className="player-card-main">
                <p className="eyebrow">Player profile</p>
                <h2>{user.displayName}</h2>
                <p className="muted">@{user.username}</p>
              </div>
              <dl className="stat-row">
                <div>
                  <dt>Games</dt>
                  <dd>{user.gamesPlayed}</dd>
                </div>
                <div>
                  <dt>Wins</dt>
                  <dd>{user.wins}</dd>
                </div>
                <div>
                  <dt>Win rate</dt>
                  <dd>{winRate}%</dd>
                </div>
              </dl>
            </>
          ) : (
            <>
              <img src="/img/avatar.png" alt="" className="avatar" />
              <div className="player-card-main">
                <p className="eyebrow">Guest player</p>
                <h2>Keep your wins</h2>
                <p className="muted">Create a free account to track games and continue on any device. Or just play as a guest.</p>
              </div>
              <div className="player-card-actions">
                <Link to="/signup" className="btn btn-game">
                  Sign up
                </Link>
                <Link to="/login" className="btn">
                  Log in
                </Link>
              </div>
            </>
          )}
        </section>

        <section>
          <h2 className="section-title">Choose your mode</h2>
          <div className="mode-grid">
            <Link to="/create" className="mode-card easy">
              <span className="mode-badge">Easy</span>
              <strong>$1,500 each</strong>
              <span>Friendly bail, gentle traps, 50 rounds. Great for a first game.</span>
            </Link>
            <Link to="/create" className="mode-card hard">
              <span className="mode-badge">Hard</span>
              <strong>$1,000 each</strong>
              <span>Costly bail, brutal traps, Swap cards to escape jail. 40 rounds.</span>
            </Link>
          </div>
        </section>

        <section>
          <h2 className="section-title">What makes it different</h2>
          <div className="deed-grid">
            {FEATURES.map((f) => (
              <article key={f.title} className="deed" style={{ '--band': f.color, '--ink': f.ink ?? '#fff' } as CSSProperties}>
                <header>
                  <span className="deed-label">Title deed</span>
                  <h3>{f.title}</h3>
                </header>
                <div className="deed-icon" aria-hidden>
                  {f.icon}
                </div>
                <p>{f.text}</p>
              </article>
            ))}
          </div>
        </section>

        <section>
          <h2 className="section-title">How it works</h2>
          <ol className="steps">
            {STEPS.map((s, i) => (
              <li key={s.title}>
                <span className="step-no">{i + 1}</span>
                <img src={s.img} alt="" />
                <strong>{s.title}</strong>
                <span>{s.text}</span>
              </li>
            ))}
          </ol>
        </section>

        <section className="final-cta">
          <h2 className="pixel-title">Ready to roll?</h2>
          <Link to="/create" className="btn btn-game btn-xl" onClick={() => sfx('coin')}>
            Create a room
          </Link>
        </section>
      </main>

      <footer className="home-footer">Up to 4 players · bots fill empty seats · works on phones</footer>
    </div>
  );
}
