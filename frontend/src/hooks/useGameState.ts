import { useCallback } from 'react';
import { useDispatch, useSelector } from 'react-redux';
import type { AppDispatch, AppRootState, Unit, Position } from '@/types';
import { selectUnit, clearHighlightedTiles, setHighlightedTiles } from '@/store/slices/gameSlice';
import { GameService } from '@/services';

export const useGameState = (gameId: string) => {
  const dispatch = useDispatch<AppDispatch>();
  const currentGame = useSelector((state: AppRootState) => state.game.currentGame);
  const selectedUnitId = useSelector((state: AppRootState) => state.game.selectedUnitId);
  const highlightedTiles = useSelector((state: AppRootState) => state.game.highlightedTiles);
  const isLoading = useSelector((state: AppRootState) => state.game.isLoading);
  const error = useSelector((state: AppRootState) => state.game.error);

  const selectUnitById = useCallback((unitId: string | null) => {
    dispatch(selectUnit(unitId));
  }, [dispatch]);

  const clearSelection = useCallback(() => {
    dispatch(selectUnit(null));
    dispatch(clearHighlightedTiles());
  }, [dispatch]);

  const loadAvailableActions = useCallback(async (unit: Unit) => {
    try {
      const [moves, attacks] = await Promise.all([
        GameService.getAvailableMoves(gameId, unit.id),
        GameService.getAvailableAttacks(gameId, unit.id),
      ]);

      const tiles = [
        ...moves.map(pos => ({ ...pos, type: 'move' as const })),
        ...attacks.map(unitId => {
          const targetUnit = currentGame?.units.find(u => u.id === unitId);
          return targetUnit ? { x: targetUnit.position.x, y: targetUnit.position.y, type: 'attack' as const } : null;
        }).filter(Boolean) as { x: number; y: number; type: 'attack' }[],
      ];

      dispatch(setHighlightedTiles(tiles));
      return { moves, attacks };
    } catch (error) {
      console.error('加载可用操作失败:', error);
      return { moves: [], attacks: [] };
    }
  }, [gameId, currentGame, dispatch]);

  const moveUnit = useCallback(async (unitId: string, targetPosition: Position) => {
    try {
      const result = await GameService.moveUnit(gameId, unitId, targetPosition);
      return result;
    } catch (error) {
      console.error('移动单位失败:', error);
      throw error;
    }
  }, [gameId]);

  const attackUnit = useCallback(async (attackerId: string, targetId: string) => {
    try {
      const result = await GameService.attackUnit(gameId, attackerId, targetId);
      return result;
    } catch (error) {
      console.error('攻击单位失败:', error);
      throw error;
    }
  }, [gameId]);

  const endTurn = useCallback(async () => {
    try {
      const result = await GameService.endTurn(gameId);
      clearSelection();
      return result;
    } catch (error) {
      console.error('结束回合失败:', error);
      throw error;
    }
  }, [gameId, clearSelection]);

  const setReady = useCallback(async (isReady: boolean) => {
    try {
      await GameService.setReady(gameId, isReady);
    } catch (error) {
      console.error('设置准备状态失败:', error);
      throw error;
    }
  }, [gameId]);

  const startGame = useCallback(async () => {
    try {
      const result = await GameService.startGame(gameId);
      return result;
    } catch (error) {
      console.error('开始游戏失败:', error);
      throw error;
    }
  }, [gameId]);

  return {
    currentGame,
    selectedUnitId,
    highlightedTiles,
    isLoading,
    error,
    selectUnit: selectUnitById,
    clearSelection,
    loadAvailableActions,
    moveUnit,
    attackUnit,
    endTurn,
    setReady,
    startGame,
  };
};
