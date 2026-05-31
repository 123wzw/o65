import type { ChatMessage } from './chat';
import type { GameEvent, GameState } from './game';
import type { Unit } from './unit';

export interface WebSocketConfig {
  url: string;
  reconnectInterval: number;
  maxReconnectAttempts: number;
  heartbeatInterval: number;
}

export interface WebSocketState {
  isConnected: boolean;
  isConnecting: boolean;
  reconnectAttempts: number;
  lastError: string | null;
  latency: number;
}

export interface StompSubscription {
  destination: string;
  id: string;
  callback: (message: WebSocketMessage) => void;
}

export interface WebSocketMessage<T = unknown> {
  type: WebSocketMessageType;
  payload: T;
  timestamp: number;
  messageId: string;
}

export type WebSocketMessageType = 
  | 'game_state_update'
  | 'game_event'
  | 'chat_message'
  | 'unit_update'
  | 'player_update'
  | 'error'
  | 'ping'
  | 'pong'
  | 'connected'
  | 'disconnected';

export interface GameStateUpdateMessage {
  gameId: string;
  state: Partial<GameState>;
}

export interface GameEventMessage {
  gameId: string;
  event: GameEvent;
}

export interface ChatMessageWrapper {
  gameId: string;
  message: ChatMessage;
}

export interface UnitUpdateMessage {
  gameId: string;
  unit: Unit;
}

export interface OutgoingWebSocketMessage {
  destination: string;
  body: Record<string, unknown>;
}

export interface MessageQueueItem {
  message: OutgoingWebSocketMessage;
  timestamp: number;
  retryCount: number;
}
