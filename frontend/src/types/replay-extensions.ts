export interface BulletComment {
  id: number;
  gameId: string;
  playerId: string;
  playerName: string;
  content: string;
  timestamp: number;
  turnNumber: number;
  positionX?: number;
  positionY?: number;
  isSpectator?: boolean;
  isKeyComment?: boolean;
  likes: number;
  color?: string;
}

export interface BulletCommentRequest {
  gameId: string;
  playerId: string;
  playerName: string;
  content: string;
  timestamp: number;
  turnNumber: number;
  positionX?: number;
  positionY?: number;
  isSpectator?: boolean;
  color?: string;
}

export interface AiDifficultyConfig {
  id?: number;
  difficultyLevel: string;
  aggressivenessBase: number;
  cooperationBase: number;
  decisionSpeedMs: number;
  visionBonus: number;
  damageBonus: number;
  defenseBonus: number;
  allowFlanking: boolean;
  allowEncirclement: boolean;
  allowFocusFire: boolean;
  allowRetreat: boolean;
}

export interface PlayerAiMatchResult {
  playerId: string;
  aiDifficulty: string;
  gameId: string;
  result: 'WIN' | 'LOSS' | 'DRAW';
  turns: number;
  playerUnitsDestroyed: number;
  aiUnitsDestroyed: number;
  playerDamageDealt: number;
  aiDamageDealt: number;
  aggressivenessScore: number;
  cooperationScore: number;
}

export interface KeyEventMarker {
  eventId: string;
  eventType: string;
  description: string;
  eventTimestamp: number;
  relativeTimeMs: number;
  roundNumber: number;
  playerId?: string;
  playerName?: string;
  eventData?: Record<string, unknown>;
  category: KeyEventCategory;
  importance: number;
}

export type KeyEventCategory = 'COMBAT' | 'STRATEGIC' | 'VICTORY' | 'OTHER';

export interface TimelineEvent {
  id: string;
  time: number;
  type: string;
  label: string;
  category: KeyEventCategory;
  importance: number;
  turnNumber: number;
  playerId?: string;
}
