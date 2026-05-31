import type { Position } from './game';

export interface Unit {
  id: string;
  name: string;
  type: UnitType;
  ownerId: string;
  team: number;
  position: Position;
  health: number;
  maxHealth: number;
  attack: number;
  defense: number;
  moveRange: number;
  attackRange: { min: number; max: number };
  visionRange: number;
  sightRange: number;
  hasMoved: boolean;
  hasAttacked: boolean;
  status: UnitStatus;
  level: number;
  experience: number;
  isSelected: boolean;
}

export type UnitType = 
  | 'infantry'
  | 'tank'
  | 'artillery'
  | 'aircraft'
  | 'ship'
  | 'helicopter'
  | 'sniper'
  | 'engineer';

export type UnitStatus = 'idle' | 'moving' | 'attacking' | 'damaged' | 'dead';

export interface UnitAnimation {
  unitId: string;
  type: AnimationType;
  startTime: number;
  duration: number;
  from?: Position;
  to?: Position;
  targetUnitId?: string;
  progress: number;
}

export type AnimationType = 'move' | 'attack' | 'damage' | 'death' | 'spawn' | 'idle';

export interface UnitSprite {
  unitId: string;
  sprite: unknown;
  healthBar: unknown;
  selectionIndicator: unknown;
}
