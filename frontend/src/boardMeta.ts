import type { GameView, TileView } from './types';

export const TOKEN_IMAGES = [1, 2, 3, 4, 5].map((n) => `/img/token/token${n}.png`);
export const TOKEN_NAMES = ['Car', 'Top hat', 'Dog', 'Anchor', 'Shoe'];
export const PLAYER_COLORS = ['#D64545', '#2F6FD6', '#2E9E5B', '#9B4DCA'];

export const GROUP_COLORS: Record<string, string> = {
  Brown: '#7B2D26',
  LightBlue: '#9CC3EC',
  Purple: '#7A1E5A',
  Orange: '#F08A5D',
  Red: '#D6336C',
  Yellow: '#F6D47A',
  Green: '#6BAF6B',
  DarkBlue: '#2F5D8A',
};

export function tileIcon(tile: TileView): string | null {
  switch (tile.type) {
    case 'RAILROAD':
      return '/img/Station.png';
    case 'UTILITY':
      return tile.name.startsWith('Water') ? '/img/waterWorks.png' : '/img/Electronic.png';
    case 'TAX':
      return '/img/TaxIncome.png';
    case 'CHANCE':
      return '/img/chanceField.png';
    case 'COMMUNITY_CHEST':
      return '/img/box.png';
    case 'JAIL':
      return '/img/InJail.png';
    case 'FREE_PARKING':
      return '/img/Airport.png';
    case 'GO_TO_JAIL':
      return '/img/goToJail.png';
    default:
      return null;
  }
}

export type Side = 'bottom' | 'left' | 'top' | 'right' | 'corner';

/** Grid position on the 11×11 board. GO is bottom-right, play goes clockwise. */
export function gridPosition(index: number): { row: number; col: number; side: Side } {
  if (index === 0) return { row: 11, col: 11, side: 'corner' };
  if (index < 10) return { row: 11, col: 11 - index, side: 'bottom' };
  if (index === 10) return { row: 11, col: 1, side: 'corner' };
  if (index < 20) return { row: 11 - (index - 10), col: 1, side: 'left' };
  if (index === 20) return { row: 1, col: 1, side: 'corner' };
  if (index < 30) return { row: 1, col: 1 + (index - 20), side: 'top' };
  if (index === 30) return { row: 1, col: 11, side: 'corner' };
  return { row: 1 + (index - 30), col: 11, side: 'right' };
}

export const TRAP_INFO: Record<string, { label: string; text: string }> = {
  ICE: { label: 'Ice', text: 'Freezes the victim (1 turn, 2 in Hard) and multiplies the rent (x2, x3 in Hard).' },
  SPRING: { label: 'Spring', text: 'Pushes the victim 2 tiles back and doubles the rent.' },
  SWAP: { label: 'Swap', text: 'You and the victim swap places.' },
};

export const money = (n: number) => (n < 0 ? `-$${Math.abs(n).toLocaleString()}` : `$${n.toLocaleString()}`);

/** Tiles a player may put in a trade: owned, and no buildings anywhere in a street's colour group. */
export function tradableTiles(game: GameView, playerId: string): TileView[] {
  return game.tiles.filter((t) => {
    if (t.ownerId !== playerId) return false;
    if (t.type !== 'PROPERTY') return true;
    return !game.tiles.some((o) => o.colorGroup === t.colorGroup && o.houses > 0);
  });
}
