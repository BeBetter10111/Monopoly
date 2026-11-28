import { Link } from 'react-router-dom';
import { TOKEN_IMAGES, money } from '../boardMeta';
import type { GameView } from '../types';

export default function GameOver({ game, onClose }: { game: GameView; onClose: () => void }) {
  const winner = game.players.find((p) => p.id === game.winnerId);
  const ranking = [...game.players].sort((a, b) => {
    if (a.bankrupt !== b.bankrupt) return a.bankrupt ? 1 : -1;
    return b.netWorth - a.netWorth;
  });

  return (
    <div className="overlay" role="dialog" aria-modal="true" aria-labelledby="game-over-title">
      <div className="card game-over">
        <p className="eyebrow">Game over</p>
        {winner ? (
          <>
            <img src={TOKEN_IMAGES[winner.tokenIndex]} alt="" className="winner-token" />
            <h1 id="game-over-title">{winner.name} wins!</h1>
          </>
        ) : (
          <h1 id="game-over-title">No winner</h1>
        )}
        <ol className="ranking">
          {ranking.map((p, i) => (
            <li key={p.id} className={p.bankrupt ? 'out' : ''}>
              <span className="rank">{i + 1}</span>
              <img src={TOKEN_IMAGES[p.tokenIndex]} alt="" />
              <span className="rank-name">{p.name}</span>
              <span>{p.bankrupt ? 'Bankrupt' : money(p.netWorth)}</span>
            </li>
          ))}
        </ol>
        <div className="btn-row">
          <Link to="/create" className="btn btn-primary">
            New game
          </Link>
          <button className="btn" type="button" onClick={onClose}>
            View board
          </button>
        </div>
      </div>
    </div>
  );
}
