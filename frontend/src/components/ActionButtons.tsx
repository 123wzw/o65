import React from 'react';
import type { Unit } from '@/types';

interface ActionButtonsProps {
  onEndTurn: () => void;
  canEndTurn: boolean;
  selectedUnit?: Unit;
}

export const ActionButtons: React.FC<ActionButtonsProps> = ({
  onEndTurn,
  canEndTurn,
  selectedUnit,
}) => {
  return (
    <div className="bg-game-panel border-t border-game-border px-4 py-3">
      <div className="flex items-center justify-between">
        <div className="flex items-center gap-2">
          {selectedUnit && (
            <>
              <button
                className="px-4 py-2 bg-game-dark border border-game-border text-game-text rounded-lg text-sm font-medium hover:bg-game-border/30 transition-colors flex items-center gap-2 disabled:opacity-50 disabled:cursor-not-allowed"
                disabled={selectedUnit.hasMoved}
                title="移动"
              >
                <svg className="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                  <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M17.657 16.657L13.414 20.9a1.998 1.998 0 01-2.827 0l-4.244-4.243a8 8 0 1111.314 0z" />
                  <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M15 11a3 3 0 11-6 0 3 3 0 016 0z" />
                </svg>
                移动
              </button>
              <button
                className="px-4 py-2 bg-game-dark border border-game-border text-game-text rounded-lg text-sm font-medium hover:bg-game-border/30 transition-colors flex items-center gap-2 disabled:opacity-50 disabled:cursor-not-allowed"
                disabled={selectedUnit.hasAttacked}
                title="攻击"
              >
                <svg className="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                  <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M13 10V3L4 14h7v7l9-11h-7z" />
                </svg>
                攻击
              </button>
              <button
                className="px-4 py-2 bg-game-dark border border-game-border text-game-text rounded-lg text-sm font-medium hover:bg-game-border/30 transition-colors flex items-center gap-2"
                title="防御"
              >
                <svg className="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                  <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M9 12l2 2 4-4m5.618-4.016A11.955 11.955 0 0112 2.944a11.955 11.955 0 01-8.618 3.04A12.02 12.02 0 003 9c0 5.591 3.824 10.29 9 11.622 5.176-1.332 9-6.03 9-11.622 0-1.042-.133-2.052-.382-3.016z" />
                </svg>
                防御
              </button>
              <button
                className="px-4 py-2 bg-game-dark border border-game-border text-game-text rounded-lg text-sm font-medium hover:bg-game-border/30 transition-colors flex items-center gap-2"
                title="技能"
              >
                <svg className="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                  <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M5 3v4M3 5h4M6 17v4m-2-2h4m5-16l2.286 6.857L21 12l-5.714 2.143L13 21l-2.286-6.857L5 12l5.714-2.143L13 3z" />
                </svg>
                技能
              </button>
            </>
          )}
        </div>

        <div className="flex items-center gap-3">
          {selectedUnit && (
            <button
              className="px-4 py-2 bg-game-warning hover:bg-game-warning/80 text-white rounded-lg text-sm font-medium transition-colors flex items-center gap-2"
              title="取消选择"
            >
              <svg className="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M6 18L18 6M6 6l12 12" />
              </svg>
              取消
            </button>
          )}
          <button
            onClick={onEndTurn}
            disabled={!canEndTurn}
            className="px-6 py-2 bg-game-accent hover:bg-game-accent/80 text-white rounded-lg font-semibold transition-colors disabled:opacity-50 disabled:cursor-not-allowed flex items-center gap-2"
          >
            <svg className="w-5 h-5" fill="none" stroke="currentColor" viewBox="0 0 24 24">
              <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M13 5l7 7-7 7M5 5l7 7-7 7" />
            </svg>
            结束回合
          </button>
        </div>
      </div>
    </div>
  );
};
