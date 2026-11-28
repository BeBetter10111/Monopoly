import { useState, type CSSProperties } from 'react';
import DiceView from './DiceView';
import AuctionPanel from './AuctionPanel';
import TurnTimer from './TurnTimer';
import { PLAYER_COLORS, TOKEN_IMAGES, money } from '../boardMeta';
import type { ActionRequest, GameView, PlayerView } from '../types';

interface Props {
  game: GameView;
  me: PlayerView | null;
  busy: boolean;
  act: (action: ActionRequest) => void;
  canTrade: boolean;
  onTrade: () => void;
}

const EFFECT_TEXT: Record<string, string> = {
  SEND_TO_JAIL: 'Send to jail',
  FREEZE: 'Freeze',
  DOWNGRADE_HOUSE: 'Downgrade',
  SWAP: 'Swap with',
};

/** The panel in the middle of the board: dice, whose turn it is, and the buttons for the current step. */
export default function TurnControls({ game, me, busy, act, canTrade, onTrade }: Props) {
  const [swapPicking, setSwapPicking] = useState(false);
  const current = game.players.find((p) => p.id === game.currentPlayerId)!;
  const myTurn = me !== null && me.id === current.id && game.phase !== 'GAME_OVER';
  const pending = game.pending;
  const others = game.players.filter((p) => p.id !== current.id && !p.bankrupt);
  const lastCard = [...game.log].reverse().find((e) => e.type === 'CARD_DRAWN');
  const recentCard = lastCard && game.log.length - game.log.indexOf(lastCard) <= 6 ? lastCard : null;

  return (
    <div className="turn-controls">
      <div className="turn-head" style={{ '--pc': PLAYER_COLORS[current.colorIndex] } as CSSProperties}>
        <img src={TOKEN_IMAGES[current.tokenIndex]} alt="" />
        <div>
          <div className="turn-who">{myTurn ? 'Your turn' : `${current.name}'s turn`}</div>
          <small className="muted">
            Turn {game.turnNumber} / {game.rules.maxTurns}
          </small>
        </div>
        {game.turnMsLeft !== null && game.phase !== 'AUCTION' && <TurnTimer msLeft={game.turnMsLeft} mine={myTurn} />}
      </div>

      <DiceView roll={game.lastRoll} rollKey={game.log.length ? game.log[game.log.length - 1].seq : 0} />

      {recentCard && (
        <div className="drawn-card">
          <img src={recentCard.message.startsWith('Chance') ? '/img/chance.png' : '/img/CommunityChest.png'} alt="" />
          <p>{recentCard.message}</p>
        </div>
      )}

      {game.phase === 'AUCTION' && game.auction && <AuctionPanel game={game} me={me} busy={busy} act={act} />}

      {!myTurn && game.phase !== 'GAME_OVER' && game.phase !== 'AUCTION' && (
        <p className="waiting-text">{current.bot ? `${current.name} is thinking...` : `Waiting for ${current.name}...`}</p>
      )}

      {myTurn && me && game.phase !== 'AUCTION' && (
        <div className="controls">
          {game.phase === 'WAITING_ROLL' && !me.inJail && (
            <button className="btn btn-primary btn-lg" type="button" disabled={busy} onClick={() => act({ type: 'ROLL' })}>
              Roll dice
            </button>
          )}

          {game.phase === 'WAITING_ROLL' && me.inJail && !swapPicking && (
            <>
              <p className="status-text">
                You are in jail ({me.jailTurns}/{game.rules.maxJailTurns} tries).
              </p>
              <div className="btn-row">
                <button className="btn btn-primary" type="button" disabled={busy} onClick={() => act({ type: 'ROLL' })}>
                  Roll for doubles
                </button>
                <button
                  className="btn"
                  type="button"
                  disabled={busy || me.balance < game.rules.bailAmount}
                  onClick={() => act({ type: 'PAY_BAIL' })}
                >
                  Pay {money(game.rules.bailAmount)}
                </button>
                {me.jailFreeCards > 0 && (
                  <button className="btn" type="button" disabled={busy} onClick={() => act({ type: 'USE_JAIL_CARD' })}>
                    Use jail card
                  </button>
                )}
                {me.swapCards > 0 && game.rules.difficulty === 'HARD' && (
                  <button className="btn" type="button" disabled={busy} onClick={() => setSwapPicking(true)}>
                    Use Swap card
                  </button>
                )}
              </div>
            </>
          )}

          {swapPicking && game.phase === 'WAITING_ROLL' && (
            <>
              <p className="status-text">Who goes to jail instead of you?</p>
              <div className="btn-row">
                {others
                  .filter((p) => !p.inJail)
                  .map((p) => (
                    <button
                      key={p.id}
                      className="btn"
                      type="button"
                      disabled={busy}
                      onClick={() => {
                        setSwapPicking(false);
                        act({ type: 'USE_SWAP_CARD', targetPlayerId: p.id });
                      }}
                    >
                      {p.name}
                    </button>
                  ))}
                <button className="btn btn-ghost" type="button" onClick={() => setSwapPicking(false)}>
                  Cancel
                </button>
              </div>
            </>
          )}

          {game.phase === 'AWAITING_DECISION' && pending?.type === 'BUY' && (
            <div className="decision">
              <p className="status-text">{pending.message}</p>
              {me.balance < pending.price && (
                <p className="hint">Not enough cash. Mortgage or sell something first (click your tiles), or skip.</p>
              )}
              <div className="btn-row">
                <button
                  className="btn btn-primary"
                  type="button"
                  disabled={busy || me.balance < pending.price}
                  onClick={() => act({ type: 'BUY' })}
                >
                  Buy for {money(pending.price)}
                </button>
                <button className="btn" type="button" disabled={busy} onClick={() => act({ type: 'DECLINE_BUY' })}>
                  Skip
                </button>
              </div>
            </div>
          )}

          {game.phase === 'AWAITING_DECISION' && pending?.type === 'AIRPLANE' && (
            <div className="decision">
              <p className="status-text">
                <img src="/img/Airport.png" alt="" className="inline-icon" /> Click any tile on the board to fly there.
              </p>
              <small className="hint">Flying past GO still pays {money(200)}.</small>
            </div>
          )}

          {game.phase === 'AWAITING_DECISION' && pending?.type === 'TARGET_PLAYER' && (
            <div className="decision">
              <p className="status-text">{pending.message}</p>
              <div className="target-list">
                {others.map((p) =>
                  pending.cardEffect === 'MOVE' ? (
                    <div key={p.id} className="target-row">
                      <span>{p.name}</span>
                      <button
                        className="btn btn-sm"
                        type="button"
                        disabled={busy}
                        onClick={() => act({ type: 'CHOOSE_PLAYER', targetPlayerId: p.id, forward: false })}
                      >
                        3 back
                      </button>
                      <button
                        className="btn btn-sm"
                        type="button"
                        disabled={busy}
                        onClick={() => act({ type: 'CHOOSE_PLAYER', targetPlayerId: p.id, forward: true })}
                      >
                        3 forward
                      </button>
                    </div>
                  ) : (
                    <button
                      key={p.id}
                      className="btn"
                      type="button"
                      disabled={busy}
                      onClick={() => act({ type: 'CHOOSE_PLAYER', targetPlayerId: p.id })}
                    >
                      {EFFECT_TEXT[pending.cardEffect ?? ''] ?? 'Choose'} {p.name}
                    </button>
                  ),
                )}
              </div>
            </div>
          )}

          {game.phase === 'POST_ROLL' && (
            <>
              {me.balance < 0 && (
                <p className="status-text danger">
                  You owe {money(-me.balance)}. Sell or mortgage within {me.debtTurnsRemaining} turn(s).
                </p>
              )}
              <div className="btn-row">
                {game.canRollAgain ? (
                  <button className="btn btn-primary btn-lg" type="button" disabled={busy} onClick={() => act({ type: 'ROLL' })}>
                    Doubles! Roll again
                  </button>
                ) : (
                  <button className="btn btn-primary btn-lg" type="button" disabled={busy} onClick={() => act({ type: 'END_TURN' })}>
                    End turn
                  </button>
                )}
              </div>
              <small className="hint">Click your tiles to build, mortgage or hide a trap.</small>
            </>
          )}

          {canTrade && !swapPicking && (game.phase === 'POST_ROLL' || (game.phase === 'WAITING_ROLL' && !me.inJail)) && (
            <button className="btn btn-sm" type="button" disabled={busy} onClick={onTrade}>
              Propose a trade
            </button>
          )}

          {me.balance < 0 && game.phase !== 'AWAITING_DECISION' && (
            <button
              className="btn btn-ghost btn-sm danger"
              type="button"
              disabled={busy}
              onClick={() => {
                if (window.confirm('Declare bankruptcy? You will leave the game.')) act({ type: 'DECLARE_BANKRUPTCY' });
              }}
            >
              Declare bankruptcy
            </button>
          )}
        </div>
      )}
    </div>
  );
}
