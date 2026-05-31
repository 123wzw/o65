import type { GameEvent } from './game';

export interface ReplayData {
  id: string;
  gameId: string;
  gameName: string;
  mapId: string;
  startTime: number;
  endTime: number;
  duration: number;
  players: ReplayPlayer[];
  events: ReplayEvent[];
  keyFrames: ReplayKeyFrame[];
  activeMarkers: ReplayMarker[];
  initialState: unknown;
  metadata: ReplayMetadata;
}

export interface ReplayPlayer {
  id: string;
  name: string;
  team: number;
  isWinner: boolean;
}

export interface ReplayEvent extends GameEvent {
  playbackTime: number;
}

export interface ReplayState {
  isPlaying: boolean;
  isPaused: boolean;
  currentTime: number;
  duration: number;
  speed: PlaybackSpeed;
  currentEventIndex: number;
  currentKeyFrameIndex: number;
  events: ReplayEvent[];
  keyFrames: ReplayKeyFrame[];
  activeMarkers: ReplayMarker[];
}

export interface ReplayKeyFrame {
  id: string;
  timestamp: number;
  eventIndex: number;
  description: string;
  state: unknown;
}

export interface ReplayMarker {
  id: string;
  type: MarkerType;
  timestamp: number;
  label: string;
  eventIndex: number;
}

export type MarkerType = 'battle' | 'capture' | 'destruction' | 'turn_change' | 'important';

export type PlaybackSpeed = 0.5 | 1 | 2 | 4;

export const PLAYBACK_SPEEDS: PlaybackSpeed[] = [0.5, 1, 2, 4];

export interface ReplayMetadata {
  totalTurns: number;
  totalUnitsDestroyed: number;
  totalDamageDealt: number;
  objectivesCaptured: number;
}
