import type { GameView, PlayerView } from '../types';

/**
 * Explains the player's own special state: kept cards, frozen, jail, debt.
 * Shown only when there is something to explain.
 */
export default function MyStatus({ game, me }: { game: GameView; me: PlayerView }) {
  const hard = game.rules.difficulty === 'HARD';
  const myTrap = game.tiles.find((t) => t.trap?.ownerId === me.id);
  const items: { icon: string; title: string; text: string }[] = [];

  if (me.frozenTurns > 0) {
    items.push({ icon: '❄️', title: 'You are frozen', text: `You will skip your next ${me.frozenTurns} turn(s).` });
  }
  if (me.inJail) {
    items.push({
      icon: '🔒',
      title: 'You are in jail',
      text: `On your turn: roll doubles, pay $${game.rules.bailAmount}${me.jailFreeCards > 0 ? ', or use your jail card' : ''}. After ${game.rules.maxJailTurns} failed rolls the bail is paid automatically.`,
    });
  }
  if (me.jailFreeCards > 0) {
    items.push({
      icon: '🎫',
      title: `Get out of jail free x${me.jailFreeCards}`,
      text: me.inJail ? 'Use it with the "Use jail card" button on your turn.' : 'Kept for later. It is offered automatically when you are in jail.',
    });
  }
  if (me.swapCards > 0) {
    items.push({
      icon: '🔄',
      title: `Swap card x${me.swapCards}`,
      text: hard
        ? me.inJail
          ? 'Use "Use Swap card" on your turn: another player goes to jail and you take their place.'
          : 'Hard mode: kept for later. If you are sent to jail, use it to make another player go instead.'
        : 'Use it from jail on your turn.',
    });
  }
  if (me.balance < 0) {
    items.push({
      icon: '⚠️',
      title: 'You are in debt',
      text: `Sell buildings or mortgage tiles (click your tiles on your turn) within ${me.debtTurnsRemaining} turn(s), or you go bankrupt.`,
    });
  }
  if (myTrap) {
    items.push({ icon: '🪤', title: 'Your hidden trap', text: `On ${myTrap.name}. Only you can see which kind it is.` });
  }

  if (items.length === 0) return null;
  return (
    <section className="panel my-status" aria-label="Your status">
      <h2 className="panel-title">You</h2>
      <ul>
        {items.map((i) => (
          <li key={i.title}>
            <span className="my-status-icon" aria-hidden>
              {i.icon}
            </span>
            <span>
              <strong>{i.title}</strong>
              <small>{i.text}</small>
            </span>
          </li>
        ))}
      </ul>
    </section>
  );
}
