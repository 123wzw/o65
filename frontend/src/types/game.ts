import type { Unit } from './unit';
import type { GameMap } from './map';
import type { Player } from './player';
import type { ChatMessage } from './chat';

export interface Position {
  x: number;
  y: number;
}

export interface GameRoom {
  id: string;
  name: string;
  hostId: string;
  hostName: string;
  players: PlayerInRoom[];
  maxPlayers: number;
  status: 'waiting' | 'playing' | 'finished';
  mapId: string;
  createdAt: number;
  hasPassword: boolean;
}

export interface PlayerInRoom {
  id: string;
  name: string;
  team: number;
  isReady: boolean;
  isObserver: boolean;
}

export interface GameState {
  id: string;
  status: 'waiting' | 'playing' | 'paused' | 'finished';
  currentTurn: number;
  currentPlayerId: string;
  phase: 'deploy' | 'move' | 'attack' | 'end';
  players: PlayerInGame[];
  units: Unit[];
  map: GameMap;
  turnStartTime: number;
  turnDuration: number;
  winner: string | null;
}

export interface PlayerInGame {
  id: string;
  name: string;
  team: number;
  isAlive: boolean;
  isConnected: boolean;
  score: number;
}

export interface GameEvent {
  id: string;
  type: GameEventType;
  timestamp: number;
  turn: number;
  data: Record<string, unknown>;
}

export type GameEventType = 
  | 'unit_moved'
  | 'unit_attacked'
  | 'unit_damaged'
  | 'unit_destroyed'
  | 'unit_spawned'
  | 'turn_started'
  | 'turn_ended'
  | 'game_started'
  | 'game_ended'
  | 'player_joined'
  | 'player_left'
  | 'chat_message';
