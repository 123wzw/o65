import React, { useEffect, useState, useCallback } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import { useDispatch, useSelector } from 'react-redux';
import type { AppDispatch, AppRootState, ChatMessage, GameEvent, Unit } from '@/types';
import { WebSocketService, GameService } from '@/services';
import { setGameState, updateGameState, setLoading, setError, selectUnit, clearHighlightedTiles } from '@/store/slices/gameSlice';
import { setUnits, updateUnit, removeUnit } from '@/store/slices/unitsSlice';
import { addMessage } from '@/store/slices/chatSlice';
import { GameCanvas } from './GameCanvas';
import { ChatPanel } from './ChatPanel';
import { PlayerList } from './PlayerList';
import { UnitInfoPanel } from './UnitInfoPanel';
import { TurnInfo } from './TurnInfo';
import { BattleLog } from './BattleLog';
import { ActionButtons } from './ActionButtons';
import { ReplayControls } from './ReplayControls';
import { toggleChat, togglePlayerList, toggleUnitInfo, toggleBattleLog } from '@/store/slices/uiSlice';

export const GameScreen: React.FC = () => {
  const { gameId } = useParams<{ gameId: string }>();
  const navigate = useNavigate();
  const dispatch = useDispatch<AppDispatch>();
  const currentPlayer = useSelector((state: AppRootState) => state.players.currentPlayer);
  const currentGame = useSelector((state: AppRootState) => state.game.currentGame);
  const units = useSelector((state: AppRootState) => state.units.units);
  const selectedUnitId = useSelector((state: AppRootState) => state.game.selectedUnitId);
  const isReplayMode = useSelector((state: AppRootState) => state.replay.isPlaying || state.replay.isPaused);
  const uiState = useSelector((state: AppRootState) => state.ui);
  const websocketState = useSelector((state: AppRootState) => state.websocket);
  const [battleEvents, setBattleEvents] = useState<GameEvent[]>([]);
  const [isReady, setIsReady] = useState(false);

  useEffect(() => {
    if (!gameId || !currentPlayer) return;
    loadGameState();
  }, [gameId, currentPlayer, dispatch]);

  useEffect(() => {
    if (!gameId || !currentPlayer) return;

    const ws = WebSocketService.getInstance();
    
    const connect = async () => {
      try {
        await ws.connect();
        
        ws.subscribe(`/topic/game/${gameId}/state`, (message) => {
          const update = WebSocketService.parseGameStateUpdate(message);
          if (update) {
            dispatch(updateGameState(update.state));
          }
        });

        ws.subscribe(`/topic/game/${gameId}/events`, (message) => {
          const eventMsg = WebSocketService.parseGameEvent(message);
          if (eventMsg) {
            handleGameEvent(eventMsg.event);
          }
        });

        ws.subscribe(`/topic/game/${gameId}/chat`, (message) => {
          const chatMsg = WebSocketService.parseChatMessage(message);
          if (chatMsg) {
            dispatch(addMessage(chatMsg.message));
          }
        });

        ws.subscribe(`/topic/game/${gameId}/units`, (message) => {
          const unitMsg = WebSocketService.parseUnitUpdate(message);
          if (unitMsg) {
            handleUnitUpdate(unitMsg.unit);
          }
        });
      } catch (error) {
        console.error('WebSocket连接失败:', error);
      }
    };

    connect();

    return () => {
      ws.disconnect();
    };
  }, [gameId, currentPlayer, dispatch]);

  const loadGameState = async () => {
    if (!gameId) return;
    
    try {
      dispatch(setLoading(true));
      const gameState = await GameService.getGameState(gameId);
      dispatch(setGameState(gameState));
      dispatch(setUnits(gameState.units));
      dispatch(setError(null));
    } catch (err) {
      dispatch(setError(err instanceof Error ? err.message : '加载游戏状态失败'));
    } finally {
      dispatch(setLoading(false));
    }
  };

  const handleGameEvent = useCallback((event: GameEvent) => {
    setBattleEvents(prev => [...prev, event]);
    
    switch (event.type) {
      case 'unit_moved':
        const moveData = event.data as { unitId: string; position: { x: number; y: number } };
        if (moveData) {
          const unit = units.find(u => u.id === moveData.unitId);
          if (unit) {
            dispatch(updateUnit({ ...unit, position: moveData.position }));
          }
        }
        break;
      case 'unit_damaged':
        const damageData = event.data as { unitId: string; health: number };
        if (damageData) {
          const unit = units.find(u => u.id === damageData.unitId);
          if (unit) {
            dispatch(updateUnit({ ...unit, health: damageData.health }));
          }
        }
        break;
      case 'unit_destroyed':
        const destroyData = event.data as { unitId: string };
        if (destroyData) {
          dispatch(removeUnit(destroyData.unitId));
        }
        break;
      case 'game_ended':
        break;
    }
  }, [units, dispatch]);

  const handleUnitUpdate = useCallback((unit: Unit) => {
    dispatch(updateUnit(unit));
  }, [dispatch]);

  const handleEndTurn = async () => {
    if (!gameId) return;
    try {
      const updatedState = await GameService.endTurn(gameId);
      dispatch(setGameState(updatedState));
      dispatch(selectUnit(null));
      dispatch(clearHighlightedTiles());
    } catch (error) {
      console.error('结束回合失败:', error);
    }
  };

  const handleSetReady = async () => {
    if (!gameId) return;
    try {
      await GameService.setReady(gameId, !isReady);
      setIsReady(!isReady);
    } catch (error) {
      console.error('设置准备状态失败:', error);
    }
  };

  const handleStartGame = async () => {
    if (!gameId) return;
    try {
      const gameState = await GameService.startGame(gameId);
      dispatch(setGameState(gameState));
      dispatch(setUnits(gameState.units));
    } catch (error) {
      console.error('开始游戏失败:', error);
    }
  };

  const handleLeaveGame = () => {
    if (!gameId) return;
    GameService.leaveRoom(gameId).catch(console.error);
    navigate('/');
  };

  const selectedUnit = units.find(u => u.id === selectedUnitId);

  if (!currentGame) {
    return (
      <div className="min-h-screen bg-game-dark flex items-center justify-center">
        <div className="text-center">
          <div className="animate-spin w-12 h-12 border-4 border-game-primary border-t-transparent rounded-full mx-auto mb-4"></div>
          <p className="text-game-text">加载游戏中...</p>
        </div>
      </div>
    );
  }

  const isCurrentPlayerTurn = currentGame.currentPlayerId === currentPlayer?.id;
  const isHost = currentGame.players.find(p => p.id === currentPlayer?.id)?.id === currentGame.players[0]?.id;

  return (
    <div className="h-screen bg-game-dark flex flex-col overflow-hidden">
      <header className="bg-game-panel border-b border-game-border px-4 py-2 flex items-center justify-between">
        <div className="flex items-center gap-4">
          <button
            onClick={handleLeaveGame}
            className="text-game-text-muted hover:text-game-text transition-colors"
          >
            <svg className="w-6 h-6" fill="none" stroke="currentColor" viewBox="0 0 24 24">
              <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M10 19l-7-7m0 0l7-7m-7 7h18" />
            </svg>
          </button>
          <div>
            <h1 className="text-lg font-semibold text-game-text">战术推演</h1>
            <p className="text-xs text-game-text-muted">
              {websocketState.isConnected ? (
                <span className="text-game-success">● 已连接</span>
              ) : (
                <span className="text-game-danger">● 连接中...</span>
              )}
            </p>
          </div>
        </div>

        <TurnInfo gameState={currentGame} />

        <div className="flex items-center gap-2">
          <button
            onClick={() => dispatch(togglePlayerList())}
            className={`p-2 rounded transition-colors ${
              uiState.showPlayerList ? 'bg-game-primary/20 text-game-primary' : 'text-game-text-muted hover:text-game-text'
            }`}
            title="玩家列表"
          >
            <svg className="w-5 h-5" fill="none" stroke="currentColor" viewBox="0 0 24 24">
              <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M12 4.354a4 4 0 110 5.292M15 21H3v-1a6 6 0 0112 0v1zm0 0h6v-1a6 6 0 00-9-5.197M13 7a4 4 0 11-8 0 4 4 0 018 0z" />
            </svg>
          </button>
          <button
            onClick={() => dispatch(toggleChat())}
            className={`p-2 rounded transition-colors ${
              uiState.showChat ? 'bg-game-primary/20 text-game-primary' : 'text-game-text-muted hover:text-game-text'
            }`}
            title="聊天"
          >
            <svg className="w-5 h-5" fill="none" stroke="currentColor" viewBox="0 0 24 24">
              <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M8 12h.01M12 12h.01M16 12h.01M21 12c0 4.418-4.03 8-9 8a9.863 9.863 0 01-4.255-.949L3 20l1.395-3.72C3.512 15.042 3 13.574 3 12c0-4.418 4.03-8 9-8s9 3.582 9 8z" />
            </svg>
          </button>
          <button
            onClick={() => dispatch(toggleBattleLog())}
            className={`p-2 rounded transition-colors ${
              uiState.showBattleLog ? 'bg-game-primary/20 text-game-primary' : 'text-game-text-muted hover:text-game-text'
            }`}
            title="战斗日志"
          >
            <svg className="w-5 h-5" fill="none" stroke="currentColor" viewBox="0 0 24 24">
              <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M9 5H7a2 2 0 00-2 2v12a2 2 0 002 2h10a2 2 0 002-2V7a2 2 0 00-2-2h-2M9 5a2 2 0 002 2h2a2 2 0 002-2M9 5a2 2 0 012-2h2a2 2 0 012 2" />
            </svg>
          </button>
        </div>
      </header>

      <div className="flex-1 flex overflow-hidden">
        <div className="flex-1 relative">
          <GameCanvas gameId={gameId!} playerId={currentPlayer?.id || ''} />
          
          {currentGame.status === 'waiting' && (
            <div className="absolute inset-0 bg-black/50 flex items-center justify-center">
              <div className="bg-game-panel border border-game-border rounded-xl p-8 text-center">
                <h2 className="text-2xl font-bold text-game-text mb-4">等待游戏开始</h2>
                <p className="text-game-text-muted mb-6">
                  玩家: {currentGame.players.length}/{currentGame.players.length} 已准备
                </p>
                <div className="flex gap-4 justify-center">
                  <button
                    onClick={handleSetReady}
                    className={`px-6 py-3 rounded-lg font-semibold transition-colors ${
                      isReady
                        ? 'bg-game-success text-white'
                        : 'bg-game-primary hover:bg-game-secondary text-white'
                    }`}
                  >
                    {isReady ? '取消准备' : '准备'}
                  </button>
                  {isHost && (
                    <button
                      onClick={handleStartGame}
                      className="px-6 py-3 bg-game-accent hover:bg-game-accent/80 text-white rounded-lg font-semibold transition-colors"
                    >
                      开始游戏
                    </button>
                  )}
                </div>
              </div>
            </div>
          )}

          {isReplayMode && <ReplayControls />}
        </div>

        <div className="w-80 bg-game-panel border-l border-game-border flex flex-col overflow-hidden">
          {uiState.showPlayerList && (
            <div className="border-b border-game-border">
              <PlayerList gameState={currentGame} currentPlayerId={currentPlayer?.id || ''} />
            </div>
          )}

          {uiState.showUnitInfo && selectedUnit && (
            <div className="border-b border-game-border">
              <UnitInfoPanel
                unit={selectedUnit}
                onClose={() => {
                  dispatch(selectUnit(null));
                  dispatch(clearHighlightedTiles());
                }}
              />
            </div>
          )}

          {uiState.showBattleLog && (
            <div className="flex-1 overflow-hidden">
              <BattleLog events={battleEvents} />
            </div>
          )}

          {uiState.showChat && (
            <div className="flex-1 overflow-hidden">
              <ChatPanel gameId={gameId!} playerId={currentPlayer?.id || ''} />
            </div>
          )}
        </div>
      </div>

      {currentGame.status === 'playing' && isCurrentPlayerTurn && (
        <ActionButtons
          onEndTurn={handleEndTurn}
          canEndTurn={true}
          selectedUnit={selectedUnit}
        />
      )}
    </div>
  );
};
