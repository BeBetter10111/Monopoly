// Mirrors the JSON returned by the Spring Boot API (web/dto/RoomView.java and GameView.java).

export type Difficulty = 'EASY' | 'HARD';
export type BotMode = 'AGGRESSIVE' | 'CONSERVATIVE' | 'NONE';
export type RoomStatus = 'WAITING' | 'PLAYING' | 'FINISHED';
export type Phase = 'WAITING_ROLL' | 'AWAITING_DECISION' | 'AUCTION' | 'POST_ROLL' | 'GAME_OVER';
export type TrapType = 'ICE' | 'SPRING' | 'SWAP';
export type TileType =
  | 'GO' | 'PROPERTY' | 'RAILROAD' | 'UTILITY' | 'TAX' | 'CHANCE'
  | 'COMMUNITY_CHEST' | 'JAIL' | 'FREE_PARKING' | 'GO_TO_JAIL' | 'OTHER';

export type ActionType =
  | 'ROLL' | 'BUY' | 'DECLINE_BUY' | 'CHOOSE_TILE' | 'CHOOSE_PLAYER'
  | 'PAY_BAIL' | 'USE_JAIL_CARD' | 'USE_SWAP_CARD'
  | 'BUILD_HOUSE' | 'SELL_HOUSE' | 'MORTGAGE' | 'REDEEM' | 'PLACE_TRAP'
  | 'BID' | 'PROPOSE_TRADE' | 'ACCEPT_TRADE' | 'REJECT_TRADE' | 'CANCEL_TRADE'
  | 'END_TURN' | 'DECLARE_BANKRUPTCY' | 'RESIGN';

export interface ActionRequest {
  type: ActionType;
  tileIndex?: number;
  targetPlayerId?: string;
  forward?: boolean;
  trapType?: TrapType;
  amount?: number;
  trade?: TradeRequest;
}

export interface TradeRequest {
  toPlayerId: string;
  giveTiles: number[];
  giveCash: number;
  getTiles: number[];
  getCash: number;
}

export interface AuctionView {
  id: number;
  tileIndex: number;
  participantIds: string[];
  biddersDone: string[];
  msLeft: number;
}

export interface TradeView {
  id: number;
  fromId: string;
  toId: string;
  giveTiles: number[];
  giveCash: number;
  getTiles: number[];
  getCash: number;
}

export interface SeatView {
  playerId: string;
  name: string;
  tokenIndex: number;
  bot: boolean;
  host: boolean;
  /** seat belongs to a logged-in account */
  registered: boolean;
}

export interface PlayerView {
  id: string;
  name: string;
  tokenIndex: number;
  colorIndex: number;
  bot: boolean;
  balance: number;
  netWorth: number;
  position: number;
  inJail: boolean;
  jailTurns: number;
  frozenTurns: number;
  jailFreeCards: number;
  swapCards: number;
  bankrupt: boolean;
  debtTurnsRemaining: number;
}

export interface TileView {
  index: number;
  name: string;
  type: TileType;
  price: number | null;
  colorGroup: string | null;
  ownerId: string | null;
  houses: number;
  mortgaged: boolean;
  mortgageTurnsLeft: number;
  currentRent: number | null;
  rentTiers: number[] | null;
  houseCost: number | null;
  taxAmount: number | null;
  mortgageValue: number | null;
  redeemCost: number | null;
  trap: { type: TrapType; ownerId: string } | null;
}

export interface PendingView {
  type: 'BUY' | 'AIRPLANE' | 'TARGET_PLAYER';
  playerId: string;
  tileIndex: number | null;
  price: number;
  message: string;
  cardEffect: 'SEND_TO_JAIL' | 'MOVE' | 'FREEZE' | 'DOWNGRADE_HOUSE' | 'SWAP' | null;
  /** players this card may be used on (TARGET_PLAYER only) */
  targetIds: string[];
}

export interface EventView {
  seq: number;
  type: string;
  playerId: string | null;
  message: string;
}

export interface RulesView {
  difficulty: Difficulty;
  bailAmount: number;
  maxJailTurns: number;
  trapCost: number;
  debtGraceTurns: number;
  maxTurns: number;
  mortgageTurnLimit: number;
}

export interface GameView {
  phase: Phase;
  currentPlayerId: string;
  canRollAgain: boolean;
  lastRoll: [number, number];
  turnNumber: number;
  winnerId: string | null;
  pending: PendingView | null;
  auction: AuctionView | null;
  trade: TradeView | null;
  /** Time before the server plays the current human's turn; null for bots / auctions. */
  turnMsLeft: number | null;
  awayPlayerIds: string[];
  players: PlayerView[];
  tiles: TileView[];
  log: EventView[];
  rules: RulesView;
}

export interface RoomView {
  id: string;
  name: string;
  difficulty: Difficulty;
  status: RoomStatus;
  humanSeats: number;
  botMode: BotMode;
  initialCapital: number;
  hostPlayerId: string;
  version: number;
  seats: SeatView[];
  game: GameView | null;
  chat: ChatMessageView[];
}

export interface ChatMessageView {
  seq: number;
  playerId: string;
  name: string;
  text: string;
  /** server time, epoch milliseconds */
  at: number;
}

export interface UserView {
  id: number;
  username: string;
  displayName: string;
  gamesPlayed: number;
  wins: number;
}

export interface AuthResponse {
  token: string;
  user: UserView;
}

export interface JoinResponse {
  roomId: string;
  playerId: string;
  secret: string;
  room: RoomView;
}
