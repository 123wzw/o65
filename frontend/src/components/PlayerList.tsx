import React from 'react';
import type { GameState, PlayerInGame } from '@/types';
import { getTeamColor } from '@/utils';

interface PlayerListProps {
  gameState: GameState;
  currentPlayerId: string;
}

export const PlayerList: React.FC<PlayerListProps> = ({ gameState, currentPlayerId }) => {
  const teams = gameState.players.reduce((acc, player) => {
    if (!acc[player.team]) {
      acc[player.team] = [];
    }
    acc[player.team].push(player);
    return acc;
  }, {} as Record<number, PlayerInGame[]>);

  return (
    <div className="p-3">
      <h3 className="text-sm font-semibold text-game-text mb-3">玩家列表</h3>
      <div className="space-y-3">
        {Object.entries(teams).map(([teamId, players]) => (
          <div key={teamId}>
            <div
              className="text-xs font-medium mb-2 flex items-center gap-2"
              style={{ color: getTeamColor(Number(teamId)) }}
            >
              <span
                className="w-3 h-3 rounded-full"
                style={{ backgroundColor: getTeamColor(Number(teamId)) }}
              />
              {teamId === '0' ? '蓝队' : teamId === '1' ? '红队' : `队伍${Number(teamId) + 1}`}
            </div>
            <div className="space-y-2">
              {players.map(player => (
                <div
                  key={player.id}
                  className={`flex items-center justify-between p-2 rounded ${
                    player.id === currentPlayerId
                      ? 'bg-game-primary/10 border border-game-primary/30'
                      : 'bg-game-dark'
                  }`}
                >
                  <div className="flex items-center gap-2">
                    <div className="relative">
                      <div
                        className="w-8 h-8 rounded-full flex items-center justify-center text-white text-sm font-bold"
                        style={{ backgroundColor: getTeamColor(player.team) }}
                      >
                        {player.name.charAt(0)}
                      </div>
                      <span
                        className={`absolute bottom-0 right-0 w-2.5 h-2.5 rounded-full border-2 border-game-panel ${
                          player.isConnected ? 'bg-game-success' : 'bg-game-text-muted'
                        }`}
                      />
                    </div>
                    <div>
                      <p className={`text-sm font-medium ${
                        player.id === currentPlayerId ? 'text-game-primary' : 'text-game-text'
                      }`}>
                        {player.name}
                        {player.id === currentPlayerId && (
                          <span className="text-xs text-game-text-muted ml-1">(你)</span>
                        )}
                      </p>
                      <p className="text-xs text-game-text-muted">
                        分数: {player.score}
                      </p>
                    </div>
                  </div>
                  {gameState.currentPlayerId === player.id && gameState.status === 'playing' && (
                    <span className="px-2 py-1 text-xs bg-game-accent/20 text-game-accent rounded animate-pulse">
                      回合中
                    </span>
                  )}
                </div>
              ))}
            </div>
          </div>
        ))}
      </div>
    </div>
  );
};
