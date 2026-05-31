import React, { useState, useRef, useEffect } from 'react';
import { useDispatch, useSelector } from 'react-redux';
import type { AppDispatch, AppRootState, ChatChannel } from '@/types';
import { WebSocketService } from '@/services';
import { setActiveChannel } from '@/store/slices/chatSlice';
import { formatRelativeTime } from '@/utils';
import { getTeamColor } from '@/utils';

interface ChatPanelProps {
  gameId: string;
  playerId: string;
}

export const ChatPanel: React.FC<ChatPanelProps> = ({ gameId, playerId }) => {
  const dispatch = useDispatch<AppDispatch>();
  const { messages, activeChannel, unreadCounts } = useSelector((state: AppRootState) => state.chat);
  const currentPlayer = useSelector((state: AppRootState) => state.players.currentPlayer);
  const [message, setMessage] = useState('');
  const messagesEndRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    messagesEndRef.current?.scrollIntoView({ behavior: 'smooth' });
  }, [messages]);

  const handleSendMessage = (e: React.FormEvent) => {
    e.preventDefault();
    if (!message.trim() || !currentPlayer) return;

    const ws = WebSocketService.getInstance();
    ws.sendChatMessage(gameId, message.trim(), activeChannel);
    setMessage('');
  };

  const channelMessages = messages.filter(m => m.channel === activeChannel || m.channel === 'all');

  return (
    <div className="flex flex-col h-full">
      <div className="p-3 border-b border-game-border">
        <div className="flex gap-1">
          {(['all', 'team'] as ChatChannel[]).map(channel => (
            <button
              key={channel}
              onClick={() => dispatch(setActiveChannel(channel))}
              className={`flex-1 py-2 px-3 text-sm font-medium rounded transition-colors relative ${
                activeChannel === channel
                  ? 'bg-game-primary text-white'
                  : 'text-game-text-muted hover:text-game-text hover:bg-game-dark'
              }`}
            >
              {channel === 'all' ? '全部' : '队伍'}
              {unreadCounts[channel] > 0 && (
                <span className="absolute -top-1 -right-1 w-4 h-4 bg-game-danger text-white text-xs rounded-full flex items-center justify-center">
                  {unreadCounts[channel]}
                </span>
              )}
            </button>
          ))}
        </div>
      </div>

      <div className="flex-1 overflow-y-auto p-3 space-y-2">
        {channelMessages.length === 0 ? (
          <div className="text-center text-game-text-muted text-sm py-8">
            暂无消息
          </div>
        ) : (
          channelMessages.map(msg => (
            <div
              key={msg.id}
              className={`${
                msg.isSystem
                  ? 'text-center text-game-text-muted text-xs py-1'
                  : msg.senderId === playerId
                  ? 'text-right'
                  : ''
              }`}
            >
              {msg.isSystem ? (
                <p>{msg.content}</p>
              ) : (
                <div className={`inline-block max-w-[80%] ${msg.senderId === playerId ? 'text-left' : ''}`}>
                  <div className="flex items-center gap-2 mb-1">
                    <span
                      className="text-xs font-medium"
                      style={{ color: getTeamColor(msg.senderId.charCodeAt(0) % 6) }}
                    >
                      {msg.senderName}
                    </span>
                    <span className="text-xs text-game-text-muted">
                      {formatRelativeTime(msg.timestamp)}
                    </span>
                  </div>
                  <div
                    className={`px-3 py-2 rounded-lg ${
                      msg.senderId === playerId
                        ? 'bg-game-primary text-white'
                        : 'bg-game-dark text-game-text'
                    }`}
                  >
                    {msg.content}
                  </div>
                </div>
              )}
            </div>
          ))
        )}
        <div ref={messagesEndRef} />
      </div>

      <form onSubmit={handleSendMessage} className="p-3 border-t border-game-border">
        <div className="flex gap-2">
          <input
            type="text"
            value={message}
            onChange={(e) => setMessage(e.target.value)}
            placeholder="输入消息..."
            className="flex-1 px-3 py-2 bg-game-dark border border-game-border rounded-lg text-game-text placeholder-game-text-muted focus:outline-none focus:border-game-primary text-sm"
          />
          <button
            type="submit"
            disabled={!message.trim()}
            className="px-4 py-2 bg-game-primary text-white rounded-lg hover:bg-game-secondary transition-colors disabled:opacity-50 disabled:cursor-not-allowed"
          >
            <svg className="w-5 h-5" fill="none" stroke="currentColor" viewBox="0 0 24 24">
              <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M12 19l9 2-9-18-9 18 9-2zm0 0v-8" />
            </svg>
          </button>
        </div>
      </form>
    </div>
  );
};
