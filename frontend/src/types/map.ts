import type { Position } from './game';

export interface GameMap {
  id: string;
  name: string;
  width: number;
  height: number;
  tileSize: number;
  tiles: Tile[][];
  spawnPoints: SpawnPoint[];
  objectives: Objective[];
}

export interface Tile {
  x: number;
  y: number;
  terrain: TerrainType;
  height: number;
  isPassable: boolean;
  coverBonus: number;
  movementCost: number;
}

export type TerrainType = 
  | 'grass'
  | 'forest'
  | 'mountain'
  | 'water'
  | 'road'
  | 'sand'
  | 'snow'
  | 'urban'
  | 'swamp';

export interface SpawnPoint {
  id: string;
  position: Position;
  team: number;
  isPrimary: boolean;
}

export interface Objective {
  id: string;
  name: string;
  position: Position;
  type: ObjectiveType;
  owner: string | null;
  captureProgress: number;
  pointsPerTurn: number;
}

export type ObjectiveType = 'capture' | 'destroy' | 'defend';

export interface FogOfWarTile {
  x: number;
  y: number;
  visibility: VisibilityState;
  lastSeenTimestamp: number;
  units: string[];
}

export type VisibilityState = 'hidden' | 'explored' | 'visible';

export interface FogOfWarState {
  tiles: FogOfWarTile[][];
  playerId: string;
  lastUpdate: number;
}
