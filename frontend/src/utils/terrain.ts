import type { Tile, TerrainType } from '@/types';

export const getTerrainName = (terrain: TerrainType): string => {
  const names: Record<TerrainType, string> = {
    grass: '草地',
    forest: '森林',
    mountain: '山地',
    water: '水域',
    road: '道路',
    sand: '沙地',
    snow: '雪地',
    urban: '城市',
    swamp: '沼泽',
  };
  return names[terrain] || '未知';
};

export const getTerrainMovementCost = (terrain: TerrainType): number => {
  const costs: Record<TerrainType, number> = {
    grass: 1,
    forest: 2,
    mountain: 3,
    water: 999,
    road: 0.5,
    sand: 2,
    snow: 2,
    urban: 1,
    swamp: 3,
  };
  return costs[terrain] || 1;
};

export const getTerrainCoverBonus = (terrain: TerrainType): number => {
  const bonuses: Record<TerrainType, number> = {
    grass: 0,
    forest: 0.3,
    mountain: 0.4,
    water: 0,
    road: 0,
    sand: 0,
    snow: 0.1,
    urban: 0.5,
    swamp: 0.2,
  };
  return bonuses[terrain] || 0;
};

export const isTerrainPassable = (terrain: TerrainType, unitType?: string): boolean => {
  const impassable: TerrainType[] = ['water'];
  if (impassable.includes(terrain)) {
    if (unitType === 'ship' || unitType === 'aircraft') return true;
    return false;
  }
  return true;
};

export const getTerrainVisionModifier = (terrain: TerrainType): number => {
  const modifiers: Record<TerrainType, number> = {
    grass: 0,
    forest: -1,
    mountain: 2,
    water: 1,
    road: 0,
    sand: 1,
    snow: 1,
    urban: -1,
    swamp: -1,
  };
  return modifiers[terrain] || 0;
};

export const getTerrainDefenseBonus = (terrain: TerrainType): number => {
  const bonuses: Record<TerrainType, number> = {
    grass: 0,
    forest: 0.2,
    mountain: 0.3,
    water: -0.2,
    road: -0.1,
    sand: 0,
    snow: 0.1,
    urban: 0.4,
    swamp: 0.1,
  };
  return bonuses[terrain] || 0;
};

export const canUnitEnterTile = (tile: Tile, unitType: string): boolean => {
  if (!tile.isPassable) return false;
  return isTerrainPassable(tile.terrain, unitType);
};

export const getTileMovementCost = (tile: Tile, unitType: string): number => {
  if (!canUnitEnterTile(tile, unitType)) return Infinity;
  
  let cost = getTerrainMovementCost(tile.terrain);
  
  if (unitType === 'aircraft' || unitType === 'helicopter') {
    cost = 0.5;
  }
  
  cost += tile.height * 0.1;
  
  return cost;
};
