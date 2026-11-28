import { useEffect } from 'react';
import { money } from '../boardMeta';
import type { RulesView } from '../types';

/** In-game rules reference, with the numbers of the current difficulty. */
export default function RulesDialog({ rules, onClose }: { rules: RulesView; onClose: () => void }) {
  useEffect(() => {
    const onKey = (e: KeyboardEvent) => e.key === 'Escape' && onClose();
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  }, [onClose]);

  return (
    <div className="overlay" role="dialog" aria-modal="true" aria-labelledby="rules-title" onClick={onClose}>
      <div className="card rules-dialog" onClick={(e) => e.stopPropagation()}>
        <div className="tile-details-head">
          <h2 id="rules-title" className="panel-title">
            How to play ({rules.difficulty === 'EASY' ? 'Easy' : 'Hard'})
          </h2>
          <button className="icon-btn" type="button" onClick={onClose} aria-label="Close rules">
            ×
          </button>
        </div>

        <section>
          <h3>Your turn</h3>
          <ol>
            <li>Roll the dice and move. Passing GO pays {money(200)}.</li>
            <li>Unowned tile: buy it, or skip and it goes to a secret-bid auction for everyone.</li>
            <li>Owned tile: pay rent. Tax tiles and some cards cost money.</li>
            <li>Click your own tiles to build, sell, mortgage, redeem or hide a trap.</li>
            <li>Doubles: roll again. Three doubles in a row: go to jail.</li>
            <li>
              Press <strong>End turn</strong>. Watch the timer next to your name: when it runs out the server plays the rest of your
              turn.
            </li>
          </ol>
        </section>

        <section>
          <h3>Chance cards that target a player</h3>
          <ul>
            <li><strong>Send to jail</strong>: the chosen player goes to jail (not someone already there).</li>
            <li><strong>Move 3 spaces</strong>: push someone 3 tiles forward or back (not a jailed player).</li>
            <li><strong>Freeze</strong>: they skip their next turn. Frozen tokens have a light-blue ring.</li>
            <li><strong>Downgrade</strong>: their most built-up city loses one building level (only players with buildings).</li>
            <li>
              <strong>Swap places</strong>:{' '}
              {rules.difficulty === 'HARD'
                ? 'in Hard mode you keep the card; when you are in jail, use it to send another player to jail instead.'
                : 'trade positions with the chosen player (not a jailed player).'}
            </li>
          </ul>
          <p className="hint">When a card has nobody it can be used on, it has no effect. Other cards: move, money, repairs, jail, Get out of jail free, and airplane (fly to any tile).</p>
        </section>

        <section>
          <h3>Traps</h3>
          <p>
            Hide one trap at a time on a tile you own ({money(rules.trapCost)}). Others only see that a trap is there, not which
            one. It fires once, on the next opponent who lands there:
          </p>
          <ul>
            <li><strong>Ice</strong>: freezes them ({rules.difficulty === 'HARD' ? '2 turns, rent x3' : '1 turn, rent x2'}) and ends their move.</li>
            <li><strong>Spring</strong>: pushes them back 2 tiles; rent x2.</li>
            <li><strong>Swap</strong>: you and the victim trade places (waits if you are in jail).</li>
          </ul>
        </section>

        <section>
          <h3>Jail, debt and mortgages</h3>
          <ul>
            <li>
              Jail: roll doubles, pay {money(rules.bailAmount)}, or use a Get out of jail free card. After {rules.maxJailTurns} failed
              rolls the bail is charged automatically.
            </li>
            <li>
              Debt: if you cannot pay, your balance goes below $0. Sell or mortgage within {rules.debtGraceTurns} of your turns, or you go
              bankrupt.
            </li>
            <li>
              Mortgage: get 50% of the price now; redeem for 55% within {rules.mortgageTurnLimit} of your turns or the bank takes the
              tile.
            </li>
            <li>A full colour group doubles the base rent and lets you build houses, then a hotel.</li>
          </ul>
        </section>

        <section>
          <h3>Trading and winning</h3>
          <ul>
            <li>On your turn: offer tiles and/or cash to another player. The offer expires when your turn ends.</li>
            <li>Last player standing wins. After {rules.maxTurns} turns the richest player (cash + property) wins.</li>
          </ul>
        </section>
      </div>
    </div>
  );
}
