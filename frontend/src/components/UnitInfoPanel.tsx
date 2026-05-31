import React from 'react';
import type { Unit } from '@/types';
import { getTeamColor, getHealthColor } from '@/utils';
import { getUnitTypeName, getUnitTypeIcon } from '@/utils';

interface UnitInfoPanelProps {
  unit: Unit;
  onClose: () => void;
}

export const UnitInfoPanel: React.FC<UnitInfoPanelProps> = ({ unit, onClose }) => {
  const healthPercent = unit.health / unit.maxHealth;
  const healthColor = getHealthColor(healthPercent);

  return (
    <div className="p-3">
      <div className="flex items-center justify-between mb-3">
        <h3 className="text-sm font-semibold text-game-text">单位信息</h3>
        <button
          onClick={onClose}
          className="text-game-text-muted hover:text-game-text transition-colors"
        >
          <svg className="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24">
            <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M6 18L18 6M6 6l12 12" />
          </svg>
        </button>
      </div>

      <div className="flex items-center gap-3 mb-4">
        <div
          className="w-14 h-14 rounded-lg flex items-center justify-center text-2xl"
          style={{ backgroundColor: `${getTeamColor(unit.team)}30` }}
        >
          {getUnitTypeIcon(unit.type)}
        </div>
        <div>
          <h4 className="font-semibold text-game-text">{getUnitTypeName(unit.type)}</h4>
          <p className="text-xs text-game-text-muted">
            等级 {unit.level} · {unit.name}
          </p>
          <div
            className="inline-block px-2 py-0.5 rounded text-xs mt-1"
            style={{
              backgroundColor: `${getTeamColor(unit.team)}20`,
              color: getTeamColor(unit.team),
            }}
          >
            {unit.team === 0 ? '蓝队' : unit.team === 1 ? '红队' : `队伍${unit.team + 1}`}
          </div>
        </div>
      </div>

      <div className="mb-4">
        <div className="flex justify-between text-xs mb-1">
          <span className="text-game-text-muted">生命值</span>
          <span style={{ color: healthColor }}>
            {unit.health}/{unit.maxHealth}
          </span>
        </div>
        <div className="w-full bg-game-dark rounded-full h-2">
          <div
            className="h-2 rounded-full transition-all duration-300"
            style={{ width: `${healthPercent}%`, backgroundColor: healthColor }}
          />
        </div>
      </div>

      <div className="grid grid-cols-3 gap-2 mb-4">
        <div className="bg-game-dark rounded-lg p-2 text-center">
          <div className="text-lg font-bold text-game-text">{unit.attack}</div>
          <div className="text-xs text-game-text-muted">攻击</div>
        </div>
        <div className="bg-game-dark rounded-lg p-2 text-center">
          <div className="text-lg font-bold text-game-text">{unit.defense}</div>
          <div className="text-xs text-game-text-muted">防御</div>
        </div>
        <div className="bg-game-dark rounded-lg p-2 text-center">
          <div className="text-lg font-bold text-game-text">{unit.sightRange}</div>
          <div className="text-xs text-game-text-muted">视野</div>
        </div>
      </div>

      <div className="space-y-2 text-xs">
        <div className="flex justify-between">
          <span className="text-game-text-muted">移动范围</span>
          <span className="text-game-text">{unit.moveRange} 格</span>
        </div>
        <div className="flex justify-between">
          <span className="text-game-text-muted">攻击范围</span>
          <span className="text-game-text">{unit.attackRange.min}-{unit.attackRange.max} 格</span>
        </div>
        <div className="flex justify-between">
          <span className="text-game-text-muted">位置</span>
          <span className="text-game-text">({unit.position.x}, {unit.position.y})</span>
        </div>
        <div className="flex justify-between">
          <span className="text-game-text-muted">状态</span>
          <span className={unit.hasMoved ? 'text-game-text-muted' : 'text-game-success'}>
            {unit.hasMoved ? '已移动' : '可移动'}
            {!unit.hasMoved && !unit.hasAttacked ? ' · ' : ''}
            {unit.hasAttacked ? ' · 已攻击' : !unit.hasMoved ? '可攻击' : ''}
          </span>
        </div>
      </div>

      <div className="mt-4 pt-3 border-t border-game-border">
        <div className="flex gap-1">
          {unit.hasMoved && (
            <span className="px-2 py-1 bg-game-warning/20 text-game-warning rounded text-xs">
              已移动
            </span>
          )}
          {unit.hasAttacked && (
            <span className="px-2 py-1 bg-game-danger/20 text-game-danger rounded text-xs">
              已攻击
            </span>
          )}
          {unit.isSelected && (
            <span className="px-2 py-1 bg-game-primary/20 text-game-primary rounded text-xs">
              已选中
            </span>
          )}
        </div>
      </div>
    </div>
  );
};
