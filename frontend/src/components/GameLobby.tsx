import React, { useState, useEffect } from 'react';
import { useDispatch, useSelector } from 'react-redux';
import { useNavigate } from 'react-router-dom';
import type { GameRoom, AppDispatch, AppRootState } from '@/types';
import { GameService } from '@/services';
import { setRooms, setLoading, setError } from '@/store/slices/gameSlice';
import { setCurrentPlayer } from '@/store/slices/playersSlice';
import { RoomCard } from './RoomCard';
import { CreateRoomModal } from './CreateRoomModal';

export const GameLobby: React.FC = () => {
  const dispatch = useDispatch<AppDispatch>();
  const navigate = useNavigate();
  const { rooms, isLoading, error } = useSelector((state: AppRootState) => state.game);
  const currentPlayer = useSelector((state: AppRootState) => state.players.currentPlayer);
  const [showCreateModal, setShowCreateModal] = useState(false);
  const [selectedMapId, setSelectedMapId] = useState<string>('');
  const [availableMaps, setAvailableMaps] = useState<{ id: string; name: string; description: string; thumbnail: string }[]>([]);

  useEffect(() => {
    if (!currentPlayer) {
      dispatch(setCurrentPlayer({
        id: 'player-' + Math.random().toString(36).substr(2, 9),
        name: '玩家' + Math.floor(Math.random() * 1000),
        avatar: '',
        level: 1,
        rank: 1000,
        wins: 0,
        losses: 0,
        online: true,
        currentGameId: null,
      }));
    }
  }, [dispatch, currentPlayer]);

  useEffect(() => {
    loadRooms();
    loadMaps();
    const interval = setInterval(loadRooms, 5000);
    return () => clearInterval(interval);
  }, [dispatch]);

  const loadRooms = async () => {
    try {
      dispatch(setLoading(true));
      const roomsData = await GameService.getRooms();
      dispatch(setRooms(roomsData));
      dispatch(setError(null));
    } catch (err) {
      dispatch(setError(err instanceof Error ? err.message : '加载房间列表失败'));
    } finally {
      dispatch(setLoading(false));
    }
  };

  const loadMaps = async () => {
    try {
      const maps = await GameService.getMaps();
      setAvailableMaps(maps);
      if (maps.length > 0) {
        setSelectedMapId(maps[0].id);
      }
    } catch (err) {
      console.error('加载地图列表失败:', err);
    }
  };

  const handleJoinRoom = async (room: GameRoom) => {
    if (!currentPlayer) return;
    
    try {
      dispatch(setLoading(true));
      const updatedRoom = await GameService.joinRoom(room.id);
      navigate(`/game/${room.id}`);
    } catch (err) {
      dispatch(setError(err instanceof Error ? err.message : '加入房间失败'));
    } finally {
      dispatch(setLoading(false));
    }
  };

  const handleCreateRoom = async (roomData: { name: string; maxPlayers: number; password?: string }) => {
    if (!currentPlayer || !selectedMapId) return;
    
    try {
      dispatch(setLoading(true));
      const newRoom = await GameService.createRoom(
        roomData.name,
        selectedMapId,
        roomData.maxPlayers,
        roomData.password
      );
      setShowCreateModal(false);
      navigate(`/game/${newRoom.id}`);
    } catch (err) {
      dispatch(setError(err instanceof Error ? err.message : '创建房间失败'));
    } finally {
      dispatch(setLoading(false));
    }
  };

  return (
    <div className="min-h-screen bg-game-dark p-6">
      <div className="max-w-7xl mx-auto">
        <header className="mb-8">
          <h1 className="text-4xl font-bold text-game-primary mb-2">战术推演系统</h1>
          <p className="text-game-text-muted">欢迎, {currentPlayer?.name || '访客'}</p>
        </header>

        <div className="flex justify-between items-center mb-6">
          <h2 className="text-2xl font-semibold text-game-text">游戏大厅</h2>
          <button
            onClick={() => setShowCreateModal(true)}
            className="px-6 py-3 bg-game-primary hover:bg-game-secondary text-white rounded-lg font-semibold transition-colors duration-200 flex items-center gap-2"
          >
            <svg className="w-5 h-5" fill="none" stroke="currentColor" viewBox="0 0 24 24">
              <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M12 4v16m8-8H4" />
            </svg>
            创建房间
          </button>
        </div>

        {error && (
          <div className="mb-6 p-4 bg-game-danger/20 border border-game-danger rounded-lg text-game-danger">
            {error}
          </div>
        )}

        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
          {isLoading ? (
            <div className="col-span-full text-center py-12 text-game-text-muted">
              <div className="animate-spin w-8 h-8 border-4 border-game-primary border-t-transparent rounded-full mx-auto mb-4"></div>
              加载中...
            </div>
          ) : rooms.length === 0 ? (
            <div className="col-span-full text-center py-12 text-game-text-muted">
              <svg className="w-16 h-16 mx-auto mb-4 opacity-50" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1} d="M19 11H5m14 0a2 2 0 012 2v6a2 2 0 01-2 2H5a2 2 0 01-2-2v-6a2 2 0 012-2m14 0V9a2 2 0 00-2-2M5 11V9a2 2 0 012-2m0 0V5a2 2 0 012-2h6a2 2 0 012 2v2M7 7h10" />
              </svg>
              <p>暂无可用房间</p>
              <p className="text-sm mt-2">点击上方按钮创建第一个房间吧！</p>
            </div>
          ) : (
            rooms.map(room => (
              <RoomCard
                key={room.id}
                room={room}
                onJoin={() => handleJoinRoom(room)}
              />
            ))
          )}
        </div>

        {availableMaps.length > 0 && (
          <div className="mt-8">
            <h3 className="text-xl font-semibold text-game-text mb-4">可用地图</h3>
            <div className="grid grid-cols-2 md:grid-cols-4 lg:grid-cols-6 gap-4">
              {availableMaps.map(map => (
                <div
                  key={map.id}
                  className={`p-4 rounded-lg border-2 cursor-pointer transition-all ${
                    selectedMapId === map.id
                      ? 'border-game-primary bg-game-primary/10'
                      : 'border-game-border bg-game-panel hover:border-game-primary/50'
                  }`}
                  onClick={() => setSelectedMapId(map.id)}
                >
                  <div className="w-full aspect-square bg-game-dark rounded mb-2 flex items-center justify-center">
                    <svg className="w-10 h-10 text-game-text-muted" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1} d="M9 20l-5.447-2.724A1 1 0 013 16.382V5.618a1 1 0 011.447-.894L9 7m0 13l6-3m-6 3V7m6 10l4.553 2.276A1 1 0 0021 18.382V7.618a1 1 0 00-.553-.894L15 4m0 13V4m0 0L9 7" />
                    </svg>
                  </div>
                  <p className="text-sm font-medium text-game-text text-center">{map.name}</p>
                </div>
              ))}
            </div>
          </div>
        )}

        {showCreateModal && (
          <CreateRoomModal
            onClose={() => setShowCreateModal(false)}
            onCreate={handleCreateRoom}
            selectedMapId={selectedMapId}
            maps={availableMaps}
            onMapSelect={setSelectedMapId}
          />
        )}
      </div>
    </div>
  );
};
