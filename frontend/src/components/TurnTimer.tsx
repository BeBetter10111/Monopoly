import { useEffect, useState } from 'react';

/** Counts down locally from the time left the server reported with the last update. */
export default function TurnTimer({ msLeft, mine }: { msLeft: number; mine: boolean }) {
  const [seconds, setSeconds] = useState(Math.ceil(msLeft / 1000));

  useEffect(() => {
    const endsAt = Date.now() + msLeft;
    const tick = () => setSeconds(Math.max(0, Math.ceil((endsAt - Date.now()) / 1000)));
    tick();
    const t = setInterval(tick, 250);
    return () => clearInterval(t);
  }, [msLeft]);

  const urgent = seconds <= 15;
  return (
    <span
      className={`turn-timer${urgent ? ' urgent' : ''}`}
      title={mine ? 'When time runs out the server plays your turn' : 'Time left for this turn'}
      aria-label={`${seconds} seconds left`}
    >
      {seconds}s{mine && urgent ? ' · hurry!' : ''}
    </span>
  );
}
