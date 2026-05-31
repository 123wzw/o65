import React, { useState } from 'react';

interface CreateRoomModalProps {
  onClose: () => void;
  onCreate: (data: { name: string; maxPlayers: number; password?: string }) => void;
  selectedMapId: string;
  maps: { id: string; name: string; description: string; thumbnail: string }[];
  onMapSelect: (mapId: string) => void;
}

export const CreateRoomModal: React.FC<CreateRoomModalProps> = ({
  onClose,
  onCreate,
  selectedMapId,
  maps,
  onMapSelect,
}) => {
  const [roomName, setRoomName] = useState('');
  const [maxPlayers, setMaxPlayers] = useState(2);
  const [password, setPassword] = useState('');
  const [hasPassword, setHasPassword] = useState(false);

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!roomName.trim()) return;
    
    onCreate({
      name: roomName.trim(),
      maxPlayers,
      password: hasPassword ? password : undefined,
    });
  };

  return (
    <div className="fixed inset-0 bg-black/70 flex items-center justify-center z-50">
      <div className="bg-game-panel border border-game-border rounded-xl p-6 w-full max-w-md mx-4">
        <div className="flex justify-between items-center mb-6">
          <h2 className="text-xl font-bold text-game-text">创建房间</h2>
          <button
            onClick={onClose}
            className="text-game-text-muted hover:text-game-text transition-colors"
          >
            <svg className="w-6 h-6" fill="none" stroke="currentColor" viewBox="0 0 24 24">
              <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M6 18L18 6M6 6l12 12" />
            </svg>
          </button>
        </div>

        <form onSubmit={handleSubmit}>
          <div className="mb-4">
            <label className="block text-game-text mb-2 font-medium">房间名称</label>
            <input
              type="text"
              value={roomName}
              onChange={(e) => setRoomName(e.target.value)}
              placeholder="输入房间名称"
              className="w-full px-4 py-3 bg-game-dark border border-game-border rounded-lg text-game-text placeholder-game-text-muted focus:outline-none focus:border-game-primary transition-colors"
              maxLength={30}
            />
          </div>

          <div className="mb-4">
            <label className="block text-game-text mb-2 font-medium">玩家数量</label>
            <div className="flex gap-2">
              {[2, 4, 6, 8].map(num => (
                <button
                  key={num}
                  type="button"
                  onClick={() => setMaxPlayers(num)}
                  className={`flex-1 py-3 rounded-lg font-medium transition-colors ${
                    maxPlayers === num
                      ? 'bg-game-primary text-white'
                      : 'bg-game-dark border border-game-border text-game-text hover:border-game-primary'
                  }`}
                >
                  {num}人
                </button>
              ))}
            </div>
          </div>

          <div className="mb-4">
            <label className="block text-game-text mb-2 font-medium">选择地图</label>
            <div className="grid grid-cols-3 gap-2 max-h-40 overflow-y-auto">
              {maps.map(map => (
                <button
                  key={map.id}
                  type="button"
                  onClick={() => onMapSelect(map.id)}
                  className={`p-3 rounded-lg border-2 transition-all ${
                    selectedMapId === map.id
                      ? 'border-game-primary bg-game-primary/10'
                      : 'border-game-border bg-game-dark hover:border-game-primary/50'
                  }`}
                >
                  <div className="w-full aspect-square bg-game-dark rounded mb-1 flex items-center justify-center">
                    <svg className="w-6 h-6 text-game-text-muted" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1} d="M9 20l-5.447-2.724A1 1 0 013 16.382V5.618a1 1 0 011.447-.894L9 7m0 13l6-3m-6 3V7m6 10l4.553 2.276A1 1 0 0021 18.382V7.618a1 1 0 00-.553-.894L15 4m0 13V4m0 0L9 7" />
                    </svg>
                  </div>
                  <p className="text-xs text-game-text truncate">{map.name}</p>
                </button>
              ))}
            </div>
          </div>

          <div className="mb-6">
            <label className="flex items-center gap-2 text-game-text mb-2 cursor-pointer">
              <input
                type="checkbox"
                checked={hasPassword}
                onChange={(e) => setHasPassword(e.target.checked)}
                className="w-4 h-4 rounded border-game-border bg-game-dark text-game-primary focus:ring-game-primary"
              />
              设置密码（可选）
            </label>
            {hasPassword && (
              <input
                type="password"
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                placeholder="输入房间密码"
                className="w-full px-4 py-3 bg-game-dark border border-game-border rounded-lg text-game-text placeholder-game-text-muted focus:outline-none focus:border-game-primary transition-colors"
              />
            )}
          </div>

          <div className="flex gap-3">
            <button
              type="button"
              onClick={onClose}
              className="flex-1 py-3 bg-game-dark border border-game-border text-game-text rounded-lg font-medium hover:bg-game-border/30 transition-colors"
            >
              取消
            </button>
            <button
              type="submit"
              disabled={!roomName.trim() || !selectedMapId}
              className="flex-1 py-3 bg-game-primary text-white rounded-lg font-medium hover:bg-game-secondary transition-colors disabled:opacity-50 disabled:cursor-not-allowed"
            >
              创建房间
            </button>
          </div>
        </form>
      </div>
    </div>
  );
};
