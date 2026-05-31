import React, { useRef, useEffect } from 'react';
import type { GameEvent } from '@/types';
import { formatRelativeTime, getTeamColor } from '@/utils';
import { getUnitTypeName } from '@/utils';

interface BattleLogProps {
  events: GameEvent[];
}

export const BattleLog: React.FC<BattleLogProps> = ({ events }) => {
  const containerRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    if (containerRef.current) {
      containerRef.current.scrollTop = containerRef.current.scrollHeight;
    }
  }, [events]);

  const renderEvent = (event: GameEvent) => {
    const timestamp = formatRelativeTime(event.timestamp);
    
    switch (event.type) {
      case 'unit_moved': {
        const data = event.data as { unitId: string; unitName: string; team: number; from: { x: number; y: number }; to: { x: number; y: number } };
        return (
          <div className="flex items-start gap-2 p-2 rounded hover:bg-game-dark/50">
            <span className="text-xs text-game-text-muted whitespace-nowrap mt-0.5">
              {timestamp}
            </span>
            <div className="flex-1">
              <span className="text-xs text-game-text-muted">移动:</span>
              <span style={{ color: getTeamColor(data.team) }} className="text-xs font-medium">
                {data.unitName}
              </span>
              <span className="text-xs text-game-text">
                {' '}从 ({data.from.x}, {data.from.y}) 到 ({data.to.x}, {data.to.y})
              </span>
            </div>
          </div>
        );
      }
      
      case 'unit_attacked': {
        const data = event.data as { attackerId: string; attackerName: string; attackerTeam: number; targetId: string; targetName: string; targetTeam: number; damage: number };
        return (
          <div className="flex items-start gap-2 p-2 rounded hover:bg-game-dark/50">
            <span className="text-xs text-game-text-muted whitespace-nowrap mt-0.5">
              {timestamp}
            </span>
            <div className="flex-1">
              <span className="text-xs text-game-text-muted">攻击:</span>
              <span style={{ color: getTeamColor(data.attackerTeam) }} className="text-xs font-medium">
                {data.attackerName}
              </span>
              <span className="text-xs text-game-text"> → </span>
              <span style={{ color: getTeamColor(data.targetTeam) }} className="text-xs font-medium">
                {data.targetName}
              </span>
              <span className="text-xs text-game-danger ml-1">
                -{data.damage} HP
              </span>
            </div>
          </div>
        );
      }
      
      case 'unit_damaged': {
        const data = event.data as { unitId: string; unitName: string; team: number; damage: number; remainingHealth: number; maxHealth: number };
        return (
          <div className="flex items-start gap-2 p-2 rounded hover:bg-game-dark/50">
            <span className="text-xs text-game-text-muted whitespace-nowrap mt-0.5">
              {timestamp}
            </span>
            <div className="flex-1">
              <span className="text-xs text-game-text-muted">受伤:</span>
              <span style={{ color: getTeamColor(data.team) }} className="text-xs font-medium">
                {data.unitName}
              </span>
              <span className="text-xs text-game-danger">
                {' '}受到 {data.damage} 点伤害
              </span>
              <span className="text-xs text-game-text-muted">
                {' '}({data.remainingHealth}/{data.maxHealth})
              </span>
            </div>
          </div>
        );
      }
      
      case 'unit_destroyed': {
        const data = event.data as { unitId: string; unitName: string; team: number; unitType: string };
        return (
          <div className="flex items-start gap-2 p-2 rounded hover:bg-game-dark/50 bg-game-danger/10">
            <span className="text-xs text-game-text-muted whitespace-nowrap mt-0.5">
              {timestamp}
            </span>
            <div className="flex-1">
              <span className="text-xs text-game-danger font-medium">
                摧毁: {getUnitTypeName(data.unitType)} {data.unitName}
              </span>
            </div>
          </div>
        );
      }
      
      case 'turn_started': {
        const data = event.data as { turnNumber: number; playerId: string; playerName: string; team: number };
        return (
          <div className="flex items-start gap-2 p-2 rounded bg-game-accent/10">
            <span className="text-xs text-game-text-muted whitespace-nowrap mt-0.5">
              {timestamp}
            </span>
            <div className="flex-1">
              <span className="text-xs text-game-accent font-medium">
                回合 {data.turnNumber}: {data.playerName} 的回合
              </span>
            </div>
          </div>
        );
      }
      
      case 'game_ended': {
        const data = event.data as { winnerId: string; winnerName: string; winnerTeam: number; reason: string };
        return (
          <div className="flex items-start gap-2 p-2 rounded bg-game-success/10">
            <span className="text-xs text-game-text-muted whitespace-nowrap mt-0.5">
              {timestamp}
            </span>
            <div className="flex-1">
              <span className="text-xs text-game-success font-bold">
                游戏结束: {data.winnerName} 获胜！
              </span>
              <span className="text-xs text-game-text-muted block">
                {data.reason}
              </span>
            </div>
          </div>
        );
      }
      
      default:
        return (
          <div className="flex items-start gap-2 p-2 rounded hover:bg-game-dark/50">
            <span className="text-xs text-game-text-muted whitespace-nowrap mt-0.5">
              {timestamp}
            </span>
            <div className="flex-1 text-xs text-game-text">
              {event.type}
            </div>
          </div>
        );
    }
  };

  return (
    <div className="h-full flex flex-col">
      <div className="p-3 border-b border-game-border">
        <h3 className="text-sm font-semibold text-game-text">战斗日志</h3>
      </div>
      <div
        ref={containerRef}
        className="flex-1 overflow-y-auto p-2 space-y-1"
      >
        {events.length === 0 ? (
          <div className="text-center text-game-text-muted text-sm py-8">
            暂无战斗事件
          </div>
        ) : (
          events.map(event => (
            <div key={event.id}>
              {renderEvent(event)}
            </div>
          ))
        )}
      </div>
    </div>
  );
};
