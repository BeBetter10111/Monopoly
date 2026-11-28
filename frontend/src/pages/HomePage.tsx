import { Link } from 'react-router-dom';
import Header from '../components/Header';

export default function HomePage() {
  return (
    <div className="page">
      <Header />
      <main className="home">
        <section className="hero">
          <img className="hero-board" src="/img/BoardGame.png" alt="The Monopoly board" />
          <div className="hero-text">
            <h1 className="pixel-title">MONOPOLY</h1>
            <p className="lead">
              Buy cities around the world, build houses, set traps and bankrupt your friends. Play online with up to 4
              players, or fill the table with bots.
            </p>
            <div className="hero-actions">
              <Link to="/create" className="btn btn-primary btn-lg">
                Create room
              </Link>
              <Link to="/join" className="btn btn-lg">
                Join room
              </Link>
            </div>
          </div>
        </section>

        <section className="rules card">
          <h2>How to play</h2>
          <ul>
            <li>Roll the dice, move, and buy the tiles you land on. Doubles let you roll again; three doubles send you to jail.</li>
            <li>Own a whole colour group to double its rent and build houses, then a hotel.</li>
            <li>
              <strong>Auctions</strong>: a tile nobody buys is auctioned; everyone places one secret bid.{' '}
              <strong>Trades</strong>: swap tiles and cash with other players on your turn.
            </li>
            <li>
              <strong>Traps</strong>: hide one on a tile you own. Ice freezes, Spring pushes back, Swap trades places.
            </li>
            <li>
              <strong>Debt</strong>: if you cannot pay, your balance goes below $0. Sell or mortgage within a few turns or
              you go bankrupt.
            </li>
            <li>
              <strong>Mortgages</strong> must be redeemed within 3 of your turns, or the bank takes the tile back.
            </li>
            <li>Last player standing wins, or the richest player when the turn limit is reached.</li>
          </ul>
        </section>
      </main>
    </div>
  );
}
