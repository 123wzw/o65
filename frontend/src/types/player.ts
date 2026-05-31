export interface Player {
  id: string;
  name: string;
  avatar: string;
  level: number;
  rank: number;
  wins: number;
  losses: number;
  online: boolean;
  currentGameId: string | null;
}

export interface PlayerStats {
  totalGames: number;
  wins: number;
  losses: number;
  draws: number;
  winRate: number;
  averageScore: number;
  totalPlayTime: number;
  unitsDestroyed: number;
  unitsLost: number;
  objectivesCaptured: number;
}

export interface PlayerPreferences {
  soundEnabled: boolean;
  musicVolume: number;
  sfxVolume: number;
  showGrid: boolean;
  showUnitNames: boolean;
  showHealthBars: boolean;
  autoEndTurn: boolean;
  animationSpeed: number;
  theme: 'dark' | 'light';
}
