import { useEffect, useRef, useCallback } from 'react';
import type { Unit, GameMap, VisibilityState } from '@/types';
import { FogOfWarService as FogOfWarServiceImpl } from '@/services';

interface UseFogOfWarOptions {
  map?: GameMap;
  playerId?: string;
  enabled?: boolean;
}

export const useFogOfWar = ({ map, playerId, enabled = true }: UseFogOfWarOptions) => {
  const fogServiceRef = useRef<FogOfWarServiceImpl | null>(null);

  useEffect(() => {
    if (!enabled || !map || !playerId) {
      fogServiceRef.current = null;
      return;
    }

    const service = FogOfWarServiceImpl.getInstance();
    service.initialize(map, playerId);
    fogServiceRef.current = service;

    return () => {
      fogServiceRef.current = null;
    };
  }, [enabled, map, playerId]);

  const updateUnits = useCallback((teamUnits: Unit[], enemyUnits: Unit[]) => {
    if (!fogServiceRef.current) return;
    fogServiceRef.current.updateUnits(teamUnits, enemyUnits);
  }, []);

  const canSeeUnit = useCallback((unit: Unit): boolean => {
    if (!fogServiceRef.current || !enabled) return true;
    return fogServiceRef.current.canSeeUnit(unit);
  }, [enabled]);

  const getTileVisibility = useCallback((x: number, y: number): VisibilityState => {
    if (!fogServiceRef.current || !enabled) return 'visible';
    return fogServiceRef.current.getTileVisibility(x, y);
  }, [enabled]);

  const isTileVisible = useCallback((x: number, y: number): boolean => {
    return getTileVisibility(x, y) === 'visible';
  }, [getTileVisibility]);

  const isTileExplored = useCallback((x: number, y: number): boolean => {
    const visibility = getTileVisibility(x, y);
    return visibility === 'visible' || visibility === 'explored';
  }, [getTileVisibility]);

  return {
    fogOfWarService: fogServiceRef.current,
    updateUnits,
    canSeeUnit,
    getTileVisibility,
    isTileVisible,
    isTileExplored,
    enabled: enabled && !!map && !!playerId,
  };
};
