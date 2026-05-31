import type { AnimationType, Position } from '@/types';

export const getAnimationDuration = (type: AnimationType, distance = 1): number => {
  const baseDurations: Record<AnimationType, number> = {
    move: 500,
    attack: 300,
    damage: 200,
    death: 1000,
    spawn: 500,
    idle: 2000,
  };
  const base = baseDurations[type] || 500;
  
  if (type === 'move') {
    return base * Math.max(1, distance);
  }
  
  return base;
};

export const getPositionOnPath = (
  path: Position[],
  progress: number,
  tileSize: number
): { x: number; y: number } => {
  if (path.length === 0) return { x: 0, y: 0 };
  if (path.length === 1) {
    return {
      x: path[0].x * tileSize + tileSize / 2,
      y: path[0].y * tileSize + tileSize / 2,
    };
  }
  
  const totalSegments = path.length - 1;
  const exactPosition = progress * totalSegments;
  const segmentIndex = Math.min(Math.floor(exactPosition), totalSegments - 1);
  const segmentProgress = exactPosition - segmentIndex;
  
  const start = path[segmentIndex];
  const end = path[segmentIndex + 1];
  
  const startX = start.x * tileSize + tileSize / 2;
  const startY = start.y * tileSize + tileSize / 2;
  const endX = end.x * tileSize + tileSize / 2;
  const endY = end.y * tileSize + tileSize / 2;
  
  return {
    x: startX + (endX - startX) * segmentProgress,
    y: startY + (endY - startY) * segmentProgress,
  };
};

export const getAttackAnimationOffset = (
  progress: number,
  isReturning: boolean
): { x: number; y: number } => {
  if (isReturning) {
    const t = (progress - 0.5) * 2;
    return {
      x: Math.sin(t * Math.PI) * -10,
      y: Math.sin(t * Math.PI) * -5,
    };
  } else {
    const t = progress * 2;
    return {
      x: Math.sin(t * Math.PI) * 20,
      y: Math.sin(t * Math.PI) * 10,
    };
  }
};

export const getDamageShakeOffset = (progress: number, intensity = 5): { x: number; y: number } => {
  const speed = 50;
  return {
    x: Math.sin(progress * Math.PI * speed) * intensity * (1 - progress),
    y: Math.cos(progress * Math.PI * speed) * intensity * (1 - progress),
  };
};

export const getDeathAnimationScale = (progress: number): number => {
  return 1 - progress * 0.8;
};

export const getDeathAnimationAlpha = (progress: number): number => {
  return 1 - progress;
};

export const getDeathAnimationRotation = (progress: number): number => {
  return progress * Math.PI * 0.5;
};

export const getSpawnAnimationScale = (progress: number): number => {
  return progress < 0.5
    ? progress * 2 * 1.2
    : 1.2 - (progress - 0.5) * 2 * 0.2;
};

export const getSpawnAnimationAlpha = (progress: number): number => {
  return Math.min(1, progress * 2);
};

export const getIdleAnimationOffset = (progress: number): { x: number; y: number } => {
  return {
    x: 0,
    y: Math.sin(progress * Math.PI * 2) * 2,
  };
};

export const getSelectionPulseScale = (time: number): number => {
  return 1 + Math.sin(time * 0.005) * 0.05;
};

export const getSelectionAlpha = (time: number): number => {
  return 0.6 + Math.sin(time * 0.005) * 0.2;
};
