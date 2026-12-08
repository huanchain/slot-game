export type SymbolCode =
  | 'WILD'
  | 'SCATTER'
  | 'EXPLORER'
  | 'IDOL'
  | 'CHEST'
  | 'AMULET'
  | 'ACE'
  | 'KING'
  | 'QUEEN'
  | 'JACK';

export type WinTier = 'NONE' | 'WIN' | 'BIG_WIN' | 'MEGA_WIN' | 'EPIC_WIN';

export type JackpotTier = 'MINI' | 'MINOR' | 'MAJOR' | 'GRAND';

export type ConnectionStatus = 'connecting' | 'connected' | 'reconnecting' | 'disconnected';

export interface JackpotPool {
  mini: number;
  minor: number;
  major: number;
  grand: number;
}

export interface GridPosition {
  reel: number;
  row: number;
}

export interface WinningLine {
  paylineNumber: number;
  colorHex: string;
  matchedSymbol: SymbolCode;
  matchCount: number;
  positions: GridPosition[];
  payout: number;
  appliedMultiplier: number;
}

export interface ScatterWin {
  scatterCount: number;
  positions: GridPosition[];
  payout: number;
  awardedFreeSpins: number;
}

export interface JackpotAward {
  tier: JackpotTier;
  amount: number;
}

export interface SpinHistoryItem {
  spinId: string;
  wagered: number;
  totalWin: number;
  winTier: WinTier;
  freeSpinUsed: boolean;
  appliedMultiplier: number;
  winningLineCount: number;
  awardedFreeSpins: number;
  jackpotTier: JackpotTier | null;
  balanceAfter: number;
  timestamp: string;
}

export interface SessionState {
  sessionId: string;
  playerId: string;
  balance: number;
  currentBet: number;
  lineBet: number;
  allowedBets: number[];
  freeSpinsRemaining: number;
  freeSpinMultiplier: number;
  totalSpins: number;
  totalWagered: number;
  totalWon: number;
  currentGrid: SymbolCode[][];
  jackpots: JackpotPool;
  history: SpinHistoryItem[];
}

export interface SpinResult {
  spinId: string;
  grid: SymbolCode[][];
  reelStops: number[];
  betAmount: number;
  freeSpinUsed: boolean;
  appliedMultiplier: number;
  winningLines: WinningLine[];
  scatterWin: ScatterWin | null;
  jackpotAward: JackpotAward | null;
  lineWinTotal: number;
  scatterWinTotal: number;
  totalWin: number;
  winTier: WinTier;
  scatterCount: number;
  session: SessionState;
}

export interface SymbolPayout {
  code: SymbolCode;
  displayName: string;
  category: 'WILD' | 'SCATTER' | 'HIGH' | 'LOW';
  payout3: number;
  payout4: number;
  payout5: number;
  payoutBasis: 'LINE_BET' | 'TOTAL_BET';
}

export interface PaylineInfo {
  lineNumber: number;
  rows: number[];
  colorHex: string;
}

export interface PaytableData {
  reels: number;
  rows: number;
  paylineCount: number;
  allowedBets: number[];
  symbols: SymbolPayout[];
  paylines: PaylineInfo[];
  freeSpinsRule: string;
  wildRule: string;
  jackpotRule: string;
}

export interface RtpSpecData {
  gameTitle: string;
  mathModelVersion: string;
  certifiedTotalRtpPercent: number;
  confidenceInterval95Percent: number;
  houseEdgePercent: number;
  baseLineRtpPercent: number;
  baseScatterRtpPercent: number;
  freeSpinsRtpPercent: number;
  jackpotRtpPercent: number;
  hitFrequencyPercent: number;
  freeSpinTriggerRatePercent: number;
  volatilityRating: string;
  standardDeviation: number;
  maxObservedWinMultiplier: number;
  paylineCount: number;
  totalReelCombinations: number;
  verifiedSampleSpins: number;
  reelStripLengths: number[];
  symbolCountsPerReel: Array<Record<string, number>>;
}

export interface BigWinBroadcast {
  playerId: string;
  winTier: string;
  amount: number;
  jackpotTier: JackpotTier | null;
  occurredAt: string;
}

export type WsMessageType =
  | 'SESSION_INIT'
  | 'SPIN'
  | 'SET_BET'
  | 'DEPOSIT'
  | 'GET_PAYTABLE'
  | 'GET_RTP'
  | 'GET_STATE'
  | 'PING'
  | 'SESSION_STATE'
  | 'SPIN_RESULT'
  | 'PAYTABLE'
  | 'RTP_SPEC'
  | 'JACKPOT_UPDATE'
  | 'BIG_WIN_BROADCAST'
  | 'PONG'
  | 'ERROR';

export interface WsEnvelope<T = unknown> {
  type: WsMessageType;
  requestId?: string | null;
  payload: T;
  timestamp?: string;
}

export interface WsErrorPayload {
  code: string;
  message: string;
}

export const ALL_SYMBOLS: SymbolCode[] = [
  'WILD',
  'SCATTER',
  'EXPLORER',
  'IDOL',
  'CHEST',
  'AMULET',
  'ACE',
  'KING',
  'QUEEN',
  'JACK',
];

export const DEFAULT_GRID: SymbolCode[][] = [
  ['EXPLORER', 'IDOL', 'ACE'],
  ['CHEST', 'WILD', 'KING'],
  ['SCATTER', 'EXPLORER', 'AMULET'],
  ['QUEEN', 'WILD', 'CHEST'],
  ['IDOL', 'JACK', 'EXPLORER'],
];
