import React, { useState, useEffect } from 'react';
import type { AiDifficultyConfig } from '@/types';
import { AiDifficultyService } from '@/services';
import './AiDifficultyPanel.css';

interface AiDifficultyPanelProps {
  playerId: string;
  baseDifficulty?: string;
  onDifficultyChange?: (config: AiDifficultyConfig) => void;
}

const AiDifficultyPanel: React.FC<AiDifficultyPanelProps> = ({
  playerId,
  baseDifficulty = 'NORMAL',
  onDifficultyChange,
}) => {
  const [difficultyLevels] = useState(['EASY', 'NORMAL', 'HARD', 'EXPERT', 'LEGENDARY']);
  const [selectedDifficulty, setSelectedDifficulty] = useState(baseDifficulty);
  const [config, setConfig] = useState<AiDifficultyConfig | null>(null);
  const [adjustedConfig, setAdjustedConfig] = useState<AiDifficultyConfig | null>(null);
  const [winRate, setWinRate] = useState<number | null>(null);
  const [loading, setLoading] = useState(false);

  useEffect(() => {
    loadDifficultyData();
  }, [playerId, selectedDifficulty]);

  const loadDifficultyData = async () => {
    if (!playerId) return;
    setLoading(true);
    try {
      const [baseConfig, adjusted, rate] = await Promise.all([
        AiDifficultyService.getDifficultyConfig(selectedDifficulty),
        AiDifficultyService.getAdjustedDifficulty(playerId, selectedDifficulty),
        AiDifficultyService.getPlayerWinRate(playerId, selectedDifficulty),
      ]);
      setConfig(baseConfig);
      setAdjustedConfig(adjusted);
      setWinRate(rate.winRate);
      onDifficultyChange?.(adjusted);
    } catch (error) {
      console.error('Failed to load difficulty data:', error);
    } finally {
      setLoading(false);
    }
  };

  const getDifficultyColor = (level: string): string => {
    const colors: Record<string, string> = {
      EASY: '#22c55e',
      NORMAL: '#3b82f6',
      HARD: '#f59e0b',
      EXPERT: '#ef4444',
      LEGENDARY: '#dc2626',
    };
    return colors[level] || '#6b7280';
  };

  const getDifficultyLabel = (level: string): string => {
    const labels: Record<string, string> = {
      EASY: '简单',
      NORMAL: '普通',
      HARD: '困难',
      EXPERT: '专家',
      LEGENDARY: '传奇',
    };
    return labels[level] || level;
  };

  const getWinRateStatus = (rate: number): { label: string; color: string } => {
    if (rate >= 0.7) return { label: '轻松碾压', color: '#22c55e' };
    if (rate >= 0.5) return { label: '势均力敌', color: '#3b82f6' };
    if (rate >= 0.3) return { label: '略有挑战', color: '#f59e0b' };
    return { label: '艰难求胜', color: '#ef4444' };
  };

  const getAdjustmentIndicator = (base: number, adjusted: number): React.ReactNode => {
    const diff = adjusted - base;
    if (Math.abs(diff) < 0.01) return null;
    return (
      <span className={`adjustment ${diff > 0 ? 'increase' : 'decrease'}`}>
        {diff > 0 ? '↑' : '↓'} {Math.abs(Math.round(diff * 100))}%
      </span>
    );
  };

  if (loading) {
    return (
      <div className="ai-difficulty-panel loading">
        <div className="loading-spinner">加载中...</div>
      </div>
    );
  }

  return (
    <div className="ai-difficulty-panel">
      <div className="panel-header">
        <h3 className="panel-title">AI 难度自适应</h3>
        <div className="win-rate-badge">
          <span className="win-rate-label">胜率</span>
          <span className="win-rate-value" style={{ color: winRate !== null ? getWinRateStatus(winRate).color : 'inherit' }}>
            {winRate !== null ? `${Math.round(winRate * 100)}%` : '-'}
          </span>
        </div>
      </div>

      <div className="difficulty-selector">
        {difficultyLevels.map(level => (
          <button
            key={level}
            className={`difficulty-button ${selectedDifficulty === level ? 'selected' : ''}`}
            style={{
              backgroundColor: selectedDifficulty === level ? getDifficultyColor(level) : 'transparent',
              borderColor: getDifficultyColor(level),
            }}
            onClick={() => setSelectedDifficulty(level)}
          >
            {getDifficultyLabel(level)}
          </button>
        ))}
      </div>

      {winRate !== null && (
        <div className="win-rate-status">
          <span className="status-icon">
            {winRate >= 0.7 ? '🔥' : winRate >= 0.5 ? '⚔️' : '💪'}
          </span>
          <span className="status-text" style={{ color: getWinRateStatus(winRate).color }}>
            {getWinRateStatus(winRate).label}
          </span>
          {winRate > 0.7 && (
            <span className="adjustment-hint">
              AI 已增强难度以匹配你的水平
            </span>
          )}
          {winRate < 0.3 && (
            <span className="adjustment-hint">
              AI 已降低难度帮助你提升
            </span>
          )}
        </div>
      )}

      {config && adjustedConfig && (
        <div className="difficulty-details">
          <div className="detail-section">
            <h4 className="section-title">基础参数</h4>
            <div className="param-grid">
              <div className="param-item">
                <span className="param-label">决策激进度</span>
                <div className="param-bar-container">
                  <div className="param-bar" style={{ width: `${config.aggressivenessBase * 100}%` }} />
                </div>
                <span className="param-value">{Math.round(config.aggressivenessBase * 100)}%</span>
              </div>

              <div className="param-item">
                <span className="param-label">协同配合度</span>
                <div className="param-bar-container">
                  <div className="param-bar" style={{ width: `${config.cooperationBase * 100}%` }} />
                </div>
                <span className="param-value">{Math.round(config.cooperationBase * 100)}%</span>
              </div>

              <div className="param-item">
                <span className="param-label">决策速度</span>
                <span className="param-value">{config.decisionSpeedMs}ms</span>
              </div>

              <div className="param-item">
                <span className="param-label">视野加成</span>
                <span className="param-value">+{config.visionBonus}格</span>
              </div>

              <div className="param-item">
                <span className="param-label">伤害加成</span>
                <span className="param-value">×{config.damageBonus.toFixed(1)}</span>
              </div>

              <div className="param-item">
                <span className="param-label">防御加成</span>
                <span className="param-value">×{config.defenseBonus.toFixed(1)}</span>
              </div>
            </div>
          </div>

          {(Math.abs(adjustedConfig.aggressivenessBase - config.aggressivenessBase) > 0.01 ||
            Math.abs(adjustedConfig.cooperationBase - config.cooperationBase) > 0.01) && (
            <div className="detail-section adjusted">
              <h4 className="section-title">
                <span className="auto-adapt-icon">⚡</span>
                自适应调整后
              </h4>
              <div className="param-grid">
                <div className="param-item">
                  <span className="param-label">决策激进度</span>
                  <div className="param-bar-container">
                    <div
                      className="param-bar adjusted"
                      style={{ width: `${adjustedConfig.aggressivenessBase * 100}%` }}
                    />
                  </div>
                  <span className="param-value">
                    {Math.round(adjustedConfig.aggressivenessBase * 100)}%
                    {getAdjustmentIndicator(config.aggressivenessBase, adjustedConfig.aggressivenessBase)}
                  </span>
                </div>

                <div className="param-item">
                  <span className="param-label">协同配合度</span>
                  <div className="param-bar-container">
                    <div
                      className="param-bar adjusted"
                      style={{ width: `${adjustedConfig.cooperationBase * 100}%` }}
                    />
                  </div>
                  <span className="param-value">
                    {Math.round(adjustedConfig.cooperationBase * 100)}%
                    {getAdjustmentIndicator(config.cooperationBase, adjustedConfig.cooperationBase)}
                  </span>
                </div>
              </div>
            </div>
          )}

          <div className="detail-section">
            <h4 className="section-title">战术能力</h4>
            <div className="tactics-grid">
              <div className={`tactic-item ${config.allowFlanking ? 'enabled' : ''}`}>
                <span className="tactic-icon">↗️</span>
                <span className="tactic-name">侧翼包抄</span>
              </div>
              <div className={`tactic-item ${config.allowEncirclement ? 'enabled' : ''}`}>
                <span className="tactic-icon">🔄</span>
                <span className="tactic-name">包围战术</span>
              </div>
              <div className={`tactic-item ${config.allowFocusFire ? 'enabled' : ''}`}>
                <span className="tactic-icon">🎯</span>
                <span className="tactic-name">集火攻击</span>
              </div>
              <div className={`tactic-item ${config.allowRetreat ? 'enabled' : ''}`}>
                <span className="tactic-icon">🏃</span>
                <span className="tactic-name">战术撤退</span>
              </div>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};

export default AiDifficultyPanel;
