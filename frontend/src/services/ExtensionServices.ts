import type { BulletComment, BulletCommentRequest, AiDifficultyConfig } from '@/types';

const API_BASE_URL = '/api';

export class BulletCommentService {
  private static async request<T>(endpoint: string, options: RequestInit = {}): Promise<T> {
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

  static async addComment(request: BulletCommentRequest): Promise<BulletComment> {
    return this.request<BulletComment>('/bullet-comments', {
      method: 'POST',
      body: JSON.stringify(request),
    });
  }

  static async getCommentsByGame(gameId: string): Promise<BulletComment[]> {
    return this.request<BulletComment[]>(`/bullet-comments/game/${gameId}`);
  }

  static async getCommentsByTimeRange(gameId: string, startTime: number, endTime: number): Promise<BulletComment[]> {
    return this.request<BulletComment[]>(
      `/bullet-comments/game/${gameId}/time-range?startTime=${startTime}&endTime=${endTime}`
    );
  }

  static async getCommentsByTurn(gameId: string, turnNumber: number): Promise<BulletComment[]> {
    return this.request<BulletComment[]>(`/bullet-comments/game/${gameId}/turn/${turnNumber}`);
  }

  static async getKeyComments(gameId: string): Promise<BulletComment[]> {
    return this.request<BulletComment[]>(`/bullet-comments/game/${gameId}/key`);
  }

  static async getPositionComments(gameId: string): Promise<BulletComment[]> {
    return this.request<BulletComment[]>(`/bullet-comments/game/${gameId}/positions`);
  }

  static async likeComment(commentId: number): Promise<BulletComment> {
    return this.request<BulletComment>(`/bullet-comments/${commentId}/like`, {
      method: 'POST',
    });
  }
}

export class AiDifficultyService {
  private static async request<T>(endpoint: string, options: RequestInit = {}): Promise<T> {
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

  static async getDifficultyConfig(difficulty: string): Promise<AiDifficultyConfig> {
    return this.request<AiDifficultyConfig>(`/ai-difficulty/config/${difficulty}`);
  }

  static async getAdjustedDifficulty(playerId: string, baseDifficulty: string): Promise<AiDifficultyConfig> {
    return this.request<AiDifficultyConfig>(
      `/ai-difficulty/adjusted/${playerId}/${baseDifficulty}`
    );
  }

  static async getPlayerWinRate(playerId: string, difficulty: string): Promise<{ playerId: string; difficulty: string; winRate: number }> {
    return this.request<{ playerId: string; difficulty: string; winRate: number }>(
      `/ai-difficulty/win-rate/${playerId}/${difficulty}`
    );
  }

  static async recordGameResult(result: {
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
  }): Promise<void> {
    await this.request('/ai-difficulty/record-game', {
      method: 'POST',
      body: JSON.stringify(result),
    });
  }
}

export class ReplayExtensionService {
  private static async request<T>(endpoint: string, options: RequestInit = {}): Promise<T> {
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

  static async getKeyEvents(gameId: string): Promise<import('@/types').KeyEventMarker[]> {
    return this.request<import('@/types').KeyEventMarker[]>(`/replays/${gameId}/key-events`);
  }

  static async getReplayInfo(gameId: string): Promise<Record<string, unknown>> {
    return this.request<Record<string, unknown>>(`/replays/${gameId}/info`);
  }
}
