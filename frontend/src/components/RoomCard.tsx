import React from 'react';
import type { GameRoom } from '@/types';
import { getTeamColor } from '@/utils';

interface RoomCardProps {
  room: GameRoom;
  onJoin: () => void;
}

export const RoomCard: React.FC<RoomCardProps> = ({ room, onJoin }) => {
  const isFull = room.players.length >= room.maxPlayers;
  const isPlaying = room.status === 'playing';
  const canJoin = !isFull && !isPlaying;

  const getStatusBadge = () => {
    switch (room.status) {
      case 'waiting':
        return (
          <span className="px-2 py-1 text-xs font-medium bg-game-success/20 text-game-success rounded">
            等待中
          </span>
        );
      case 'playing':
        return (
          <span className="px-2 py-1 text-xs font-medium bg-game-warning/20 text-game-warning rounded">
            游戏中
          </span>
        );
      case 'finished':
        return (
          <span className="px-2 py-1 text-xs font-medium bg-game-text-muted/20 text-game-text-muted rounded">
            已结束
          </span>
        );
    }
  };

  return (
    <div className="bg-game-panel border border-game-border rounded-lg p-4 hover:border-game-primary/50 transition-colors duration-200">
      <div className="flex justify-between items-start mb-3">
        <div>
          <h3 className="text-lg font-semibold text-game-text mb-1">{room.name}</h3>
          <p className="text-sm text-game-text-muted">房主: {room.hostName}</p>
        </div>
        <div className="flex items-center gap-2">
          {room.hasPassword && (
            <svg className="w-4 h-4 text-game-text-muted" fill="none" stroke="currentColor" viewBox="0 0 24 24">
              <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M12 15v2m-6 4h12a2 2 0 002-2v-6a2 2 0 00-2-2H6a2 2 0 00-2 2v6a2 2 0 002 2zm10-10V7a4 4 0 00-8 0v4h8z" />
            </svg>
          )}
          {getStatusBadge()}
        </div>
      </div>

      <div className="mb-4">
        <div className="flex items-center gap-2 mb-2">
          <span className="text-game-text-muted text-sm">玩家:</span>
          <span className="text-game-text text-sm">
            {room.players.length}/{room.maxPlayers}
          </span>
        </div>
        <div className="w-full bg-game-dark rounded-full h-2">
          <div
            className="h-2 rounded-full transition-all duration-300"
            style={{
              width: `${(room.players.length / room.maxPlayers) * 100}%`,
              backgroundColor: isFull ? '#ef4444' : '#3b82f6',
            }}
          />
        </div>
      </div>

      <div className="flex flex-wrap gap-1 mb-4">
        {room.players.map(player => (
          <div
            key={player.id}
            className="flex items-center gap-1 px-2 py-1 rounded text-xs"
            style={{
              backgroundColor: `${getTeamColor(player.team)}20`,
              color: getTeamColor(player.team),
            }}
          >
            <span
              className="w-2 h-2 rounded-full"
              style={{ backgroundColor: getTeamColor(player.team) }}
            />
            {player.name}
            {player.isReady && <span className="text-game-success ml-1">✓</span>}
          </div>
        ))}
      </div>

      <div className="flex items-center justify-between">
        <span className="text-xs text-game-text-muted">
          {new Date(room.createdAt).toLocaleString('zh-CN', {
            month: '2-digit',
            day: '2-digit',
            hour: '2-digit',
            minute: '2-digit',
          })}
        </span>
        <button
          onClick={onJoin}
          disabled={!canJoin}
          className={`px-4 py-2 rounded font-medium transition-colors duration-200 ${
            canJoin
              ? 'bg-game-primary hover:bg-game-secondary text-white'
              : 'bg-game-text-muted/20 text-game-text-muted cursor-not-allowed'
          }`}
        >
          {isPlaying ? '观战' : isFull ? '已满' : '加入'}
        </button>
      </div>
    </div>
  );
};
