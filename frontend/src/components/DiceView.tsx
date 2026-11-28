export default function DiceView({ roll, rollKey }: { roll: [number, number]; rollKey: number }) {
  if (!roll[0]) {
    return (
      <div className="dice" aria-hidden>
        <img src="/img/Dice/6.png" alt="" className="die idle" />
        <img src="/img/Dice/6.png" alt="" className="die idle" />
      </div>
    );
  }
  return (
    <div className="dice" key={rollKey} aria-label={`Dice: ${roll[0]} and ${roll[1]}`}>
      <img src={`/img/Dice/${roll[0]}.png`} alt="" className="die rolled" />
      <img src={`/img/Dice/${roll[1]}.png`} alt="" className="die rolled" style={{ animationDelay: '60ms' }} />
    </div>
  );
}
