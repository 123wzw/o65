import type { GameRoom, GameState, Position, Unit } from '@/types';

const API_BASE_URL = '/api';

export class GameService {
  private static async request<T>(
    endpoint: string,
    options: RequestInit = {}
  ): Promise<T> {
    const response = await fetch(`${API_BASE_URL}${endpoint}`, {
      headers: {
        'Content-Type': 'application/json',
        ...options.headers,
      },
      credentials: 'include',
      ...options,
    });

    if (!response.ok) {
      throw new Error(`HTTP error! status: ${response.status}`);
    }

    return response.json();
  }

  static async getRooms(): Promise<GameRoom[]> {
    return this.request<GameRoom[]>('/game/rooms');
  }

  static async createRoom(
    name: string,
    mapId: string,
    maxPlayers: number,
    password?: string
  ): Promise<GameRoom> {
    return this.request<GameRoom>('/game/rooms', {
      method: 'POST',
      body: JSON.stringify({ name, mapId, maxPlayers, password }),
    });
  }

  static async joinRoom(roomId: string, password?: string): Promise<GameRoom> {
    return this.request<GameRoom>(`/game/rooms/${roomId}/join`, {
      method: 'POST',
      body: JSON.stringify({ password }),
    });
  }

  static async leaveRoom(roomId: string): Promise<void> {
    return this.request<void>(`/game/rooms/${roomId}/leave`, {
      method: 'POST',
    });
  }

  static async setReady(roomId: string, isReady: boolean): Promise<void> {
    return this.request<void>(`/game/rooms/${roomId}/ready`, {
      method: 'POST',
      body: JSON.stringify({ isReady }),
    });
  }

  static async startGame(roomId: string): Promise<GameState> {
    return this.request<GameState>(`/game/rooms/${roomId}/start`, {
      method: 'POST',
    });
  }

  static async getGameState(gameId: string): Promise<GameState> {
    return this.request<GameState>(`/game/${gameId}/state`);
  }

  static async moveUnit(
    gameId: string,
    unitId: string,
    targetPosition: Position
  ): Promise<Unit> {
    return this.request<Unit>(`/game/${gameId}/units/${unitId}/move`, {
      method: 'POST',
      body: JSON.stringify(targetPosition),
    });
  }

  static async attackUnit(
    gameId: string,
    attackerId: string,
    targetId: string
  ): Promise<{ attacker: Unit; target: Unit; damage: number }> {
    return this.request<{ attacker: Unit; target: Unit; damage: number }>(
      `/game/${gameId}/units/${attackerId}/attack`,
      {
        method: 'POST',
        body: JSON.stringify({ targetId }),
      }
    );
  }

  static async endTurn(gameId: string): Promise<GameState> {
    return this.request<GameState>(`/game/${gameId}/turn/end`, {
      method: 'POST',
    });
  }

  static async getAvailableMoves(
    gameId: string,
    unitId: string
  ): Promise<Position[]> {
    return this.request<Position[]>(`/game/${gameId}/units/${unitId}/moves`);
  }

  static async getAvailableAttacks(
    gameId: string,
    unitId: string
  ): Promise<string[]> {
    return this.request<string[]>(`/game/${gameId}/units/${unitId}/attacks`);
  }

  static async getReplayList(): Promise<{ id: string; name: string; date: number; players: string[] }[]> {
    return this.request<{ id: string; name: string; date: number; players: string[] }[]>(
      '/game/replays'
    );
  }

  static async getReplay(replayId: string): Promise<unknown> {
    return this.request<unknown>(`/game/replays/${replayId}`);
  }

  static async getMaps(): Promise<{ id: string; name: string; description: string; thumbnail: string }[]> {
    return this.request<{ id: string; name: string; description: string; thumbnail: string }[]>(
      '/game/maps'
    );
  }
}
