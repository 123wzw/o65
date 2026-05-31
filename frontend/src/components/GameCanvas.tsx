import React, { useEffect, useRef, useCallback } from 'react';
import { useDispatch, useSelector } from 'react-redux';
import type { AppDispatch, AppRootState, Position, Unit } from '@/types';
import { GameRenderer } from '@/game';
import { selectUnit, clearHighlightedTiles, setHighlightedTiles } from '@/store/slices/gameSlice';
import { setZoomLevel, setPanOffset } from '@/store/slices/uiSlice';
import { GameService } from '@/services';

interface GameCanvasProps {
  gameId: string;
  playerId: string;
}

export const GameCanvas: React.FC<GameCanvasProps> = ({ gameId, playerId }) => {
  const dispatch = useDispatch<AppDispatch>();
  const containerRef = useRef<HTMLDivElement>(null);
  const gameRendererRef = useRef<GameRenderer | null>(null);
  const currentGame = useSelector((state: AppRootState) => state.game.currentGame);
  const selectedUnitId = useSelector((state: AppRootState) => state.game.selectedUnitId);
  const highlightedTiles = useSelector((state: AppRootState) => state.game.highlightedTiles);

  const handleTileClick = useCallback(async (position: Position) => {
    if (!gameRendererRef.current || !currentGame || !selectedUnitId) return;

    const selectedUnit = currentGame.units.find(u => u.id === selectedUnitId);
    if (!selectedUnit || selectedUnit.ownerId !== playerId) return;

    const isHighlighted = highlightedTiles.some(
      t => t.x === position.x && t.y === position.y && t.type === 'move'
    );

    if (isHighlighted) {
      try {
        const updatedUnit = await GameService.moveUnit(gameId, selectedUnitId, position);
        const path = [selectedUnit.position, position];
        gameRendererRef.current.animateMove(selectedUnit, path, () => {
          dispatch(selectUnit(null));
          dispatch(clearHighlightedTiles());
        });
      } catch (error) {
        console.error('移动单位失败:', error);
      }
    } else {
      dispatch(selectUnit(null));
      dispatch(clearHighlightedTiles());
    }
  }, [gameId, playerId, currentGame, selectedUnitId, highlightedTiles, dispatch]);

  const handleUnitClick = useCallback(async (unit: Unit) => {
    if (!gameRendererRef.current || !currentGame) return;

    if (selectedUnitId && unit.id !== selectedUnitId) {
      const selectedUnit = currentGame.units.find(u => u.id === selectedUnitId);
      if (selectedUnit && selectedUnit.ownerId === playerId && !selectedUnit.hasAttacked) {
        const isAttackTarget = highlightedTiles.some(
          t => t.x === unit.position.x && t.y === unit.position.y && t.type === 'attack'
        );

        if (isAttackTarget && unit.ownerId !== playerId) {
          try {
            const result = await GameService.attackUnit(gameId, selectedUnitId, unit.id);
            gameRendererRef.current.animateAttack(selectedUnit, result.target, () => {
              gameRendererRef.current?.animateDamage(result.target, () => {
                if (result.target.health <= 0) {
                  gameRendererRef.current?.animateDeath(result.target);
                }
              });
            });
            dispatch(selectUnit(null));
            dispatch(clearHighlightedTiles());
            return;
          } catch (error) {
            console.error('攻击失败:', error);
          }
        }
      }
    }

    dispatch(selectUnit(unit.id));
    
    if (unit.ownerId === playerId && !unit.hasMoved) {
      try {
        const [moves, attacks] = await Promise.all([
          GameService.getAvailableMoves(gameId, unit.id),
          GameService.getAvailableAttacks(gameId, unit.id),
        ]);

        const tiles = [
          ...moves.map(pos => ({ ...pos, type: 'move' as const })),
          ...attacks.map(unitId => {
            const targetUnit = currentGame.units.find(u => u.id === unitId);
            return targetUnit ? { x: targetUnit.position.x, y: targetUnit.position.y, type: 'attack' as const } : null;
          }).filter(Boolean) as { x: number; y: number; type: 'attack' }[],
        ];

        dispatch(setHighlightedTiles(tiles));
        gameRendererRef.current.highlightTiles(tiles, currentGame.map.tileSize);
      } catch (error) {
        console.error('获取可用操作失败:', error);
      }
    } else {
      dispatch(clearHighlightedTiles());
      gameRendererRef.current.clearHighlights();
    }

    gameRendererRef.current.selectUnit(unit.id);
  }, [gameId, playerId, currentGame, selectedUnitId, highlightedTiles, dispatch]);

  const handleUnitRightClick = useCallback((unit: Unit) => {
    console.log('右键点击单位:', unit);
  }, []);

  const handleMapPan = useCallback((offset: Position) => {
    dispatch(setPanOffset(offset));
  }, [dispatch]);

  const handleZoom = useCallback((zoom: number) => {
    dispatch(setZoomLevel(zoom));
  }, [dispatch]);

  useEffect(() => {
    if (!containerRef.current || !currentGame) return;

    const container = containerRef.current;
    const width = container.clientWidth;
    const height = container.clientHeight;

    gameRendererRef.current = new GameRenderer(
      { container, width, height },
      {
        onTileClick: handleTileClick,
        onUnitClick: handleUnitClick,
        onUnitRightClick: handleUnitRightClick,
        onMapPan: handleMapPan,
        onZoom: handleZoom,
      }
    );

    gameRendererRef.current.loadGame(currentGame, playerId);

    return () => {
      gameRendererRef.current?.destroy();
      gameRendererRef.current = null;
    };
  }, [currentGame, playerId, handleTileClick, handleUnitClick, handleUnitRightClick, handleMapPan, handleZoom]);

  useEffect(() => {
    if (gameRendererRef.current && currentGame) {
      gameRendererRef.current.updateGameState(currentGame, playerId);
    }
  }, [currentGame, playerId]);

  useEffect(() => {
    if (gameRendererRef.current && highlightedTiles.length > 0 && currentGame) {
      gameRendererRef.current.highlightTiles(highlightedTiles, currentGame.map.tileSize);
    } else if (gameRendererRef.current) {
      gameRendererRef.current.clearHighlights();
    }
  }, [highlightedTiles, currentGame]);

  useEffect(() => {
    if (gameRendererRef.current) {
      gameRendererRef.current.selectUnit(selectedUnitId);
    }
  }, [selectedUnitId]);

  return (
    <div
      ref={containerRef}
      className="w-full h-full bg-game-dark overflow-hidden"
    />
  );
};
