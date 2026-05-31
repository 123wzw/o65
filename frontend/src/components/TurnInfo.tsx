import React from 'react';
import type { GameState } from '@/types';
import { getTeamColor } from '@/utils';

interface TurnInfoProps {
  gameState: GameState;
}

export const TurnInfo: React.FC<TurnInfoProps> = ({ gameState }) => {
  const currentPlayer = gameState.players.find(p => p.id === gameState.currentPlayerId);
  const isPlaying = gameState.status === 'playing';

  return (
    <div className="flex items-center gap-4">
      <div className="text-center">
        <div className="text-2xl font-bold text-game-text">
          {gameState.currentTurn}
        </div>
        <div className="text-xs text-game-text-muted">回合</div>
      </div>

      <div className="w-px h-10 bg-game-border" />

      {isPlaying && currentPlayer ? (
        <div className="flex items-center gap-2">
          <div
            className="w-10 h-10 rounded-full flex items-center justify-center text-white font-bold animate-pulse"
            style={{ backgroundColor: getTeamColor(currentPlayer.team) }}
          >
            {currentPlayer.name.charAt(0)}
          </div>
          <div>
            <div className="text-sm font-medium text-game-text">
              {currentPlayer.name}
            </div>
            <div
              className="text-xs font-medium"
              style={{ color: getTeamColor(currentPlayer.team) }}
            >
              {currentPlayer.team === 0 ? '蓝队' : '红队'} 回合
            </div>
          </div>
        </div>
      ) : (
        <div>
          <div className="text-sm font-medium text-game-text">
            {gameState.status === 'waiting' && '等待开始'}
            {gameState.status === 'finished' && '游戏结束'}
          </div>
          <div className="text-xs text-game-text-muted">
            {gameState.status === 'waiting' && '玩家准备中...'}
            {gameState.status === 'finished' && gameState.winner && (
              `获胜者: ${gameState.players.find(p => p.id === gameState.winner)?.name || '未知'}`
            )}
          </div>
        </div>
      )}
    </div>
  );
};
