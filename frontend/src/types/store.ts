import type { GameState, GameRoom } from './game';
import type { Unit, UnitAnimation } from './unit';
import type { Player } from './player';
import type { ChatMessage } from './chat';
import type { ReplayState } from './replay';
import type { FogOfWarState } from './map';
import type { WebSocketState } from './websocket';

export interface AppRootState {
  game: GameStoreState;
  units: UnitsStoreState;
  players: PlayersStoreState;
  chat: ChatStoreState;
  replay: ReplayState;
  fogOfWar: FogOfWarState;
  websocket: WebSocketState;
  ui: UIStoreState;
}

export interface GameStoreState {
  rooms: GameRoom[];
  currentGame: GameState | null;
  selectedUnitId: string | null;
  highlightedTiles: { x: number; y: number; type: 'move' | 'attack' | 'vision' }[];
  isLoading: boolean;
  error: string | null;
}

export interface UnitsStoreState {
  units: Unit[];
  animations: UnitAnimation[];
  isLoading: boolean;
  error: string | null;
}

export interface PlayersStoreState {
  players: Player[];
  currentPlayer: Player | null;
  isLoading: boolean;
  error: string | null;
}

export interface ChatStoreState {
  messages: ChatMessage[];
  activeChannel: string;
  unreadCounts: Record<string, number>;
  isLoading: boolean;
  error: string | null;
}

export interface UIStoreState {
  showPlayerList: boolean;
  showChat: boolean;
  showUnitInfo: boolean;
  showBattleLog: boolean;
  showSettings: boolean;
  isSidebarOpen: boolean;
  activeTab: string;
  sidebarCollapsed: boolean;
  zoomLevel: number;
  panOffset: { x: number; y: number };
  theme: 'dark' | 'light';
  soundEnabled: boolean;
  musicEnabled: boolean;
}

export type AppDispatch = typeof import('@/store').store.dispatch;
