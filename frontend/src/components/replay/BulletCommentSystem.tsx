import React, { useState, useEffect, useCallback, useRef } from 'react';
import type { BulletComment, BulletCommentRequest } from '@/types';
import { BulletCommentService } from '@/services';
import './BulletCommentSystem.css';

interface BulletCommentSystemProps {
  gameId: string;
  playerId: string;
  playerName: string;
  currentTime: number;
  currentTurn: number;
  isSpectator?: boolean;
  isPlaying: boolean;
  visible?: boolean;
  onCommentAnchor?: (x: number, y: number) => void;
}

const BulletCommentSystem: React.FC<BulletCommentSystemProps> = ({
  gameId,
  playerId,
  playerName,
  currentTime,
  currentTurn,
  isSpectator = true,
  isPlaying,
  visible = true,
  onCommentAnchor,
}) => {
  const [comments, setComments] = useState<BulletComment[]>([]);
  const [visibleComments, setVisibleComments] = useState<BulletComment[]>([]);
  const [newComment, setNewComment] = useState('');
  const [commentColor, setCommentColor] = useState('#ffffff');
  const [anchorMode, setAnchorMode] = useState(false);
  const [anchorPosition, setAnchorPosition] = useState<{ x: number; y: number } | null>(null);
  const [showInput, setShowInput] = useState(false);
  const commentsRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    if (gameId) {
      BulletCommentService.getCommentsByGame(gameId).then(setComments);
    }
  }, [gameId]);

  useEffect(() => {
    const timeWindow = 3000;
    const visible = comments.filter(
      c => Math.abs(c.timestamp - currentTime) < timeWindow
    );
    setVisibleComments(visible);
  }, [comments, currentTime]);

  const handleSendComment = useCallback(async () => {
    if (!newComment.trim() || !gameId) return;

    const request: BulletCommentRequest = {
      gameId,
      playerId,
      playerName,
      content: newComment,
      timestamp: currentTime,
      turnNumber: currentTurn,
      positionX: anchorPosition?.x,
      positionY: anchorPosition?.y,
      isSpectator,
      color: commentColor,
    };

    try {
      const comment = await BulletCommentService.addComment(request);
      setComments(prev => [...prev, comment]);
      setNewComment('');
      setAnchorPosition(null);
      setAnchorMode(false);
      setShowInput(false);
    } catch (error) {
      console.error('Failed to send comment:', error);
    }
  }, [gameId, playerId, playerName, newComment, currentTime, currentTurn, anchorPosition, isSpectator, commentColor]);

  const handleMapClick = useCallback((x: number, y: number) => {
    if (anchorMode) {
      setAnchorPosition({ x, y });
      setAnchorMode(false);
    }
  }, [anchorMode]);

  const handleKeyPress = useCallback((e: React.KeyboardEvent) => {
    if (e.key === 'Enter' && !e.shiftKey) {
      e.preventDefault();
      handleSendComment();
    }
    if (e.key === 'Escape') {
      setShowInput(false);
      setAnchorMode(false);
      setAnchorPosition(null);
    }
  }, [handleSendComment]);

  const handleLike = useCallback(async (commentId: number) => {
    try {
      await BulletCommentService.likeComment(commentId);
      setComments(prev =>
        prev.map(c => (c.id === commentId ? { ...c, likes: c.likes + 1 } : c))
      );
    } catch (error) {
      console.error('Failed to like comment:', error);
    }
  }, []);

  const colors = ['#ffffff', '#f87171', '#fbbf24', '#34d399', '#60a5fa', '#a78bfa'];

  if (!visible) return null;

  return (
    <div className="bullet-comment-system">
      {isPlaying && (
        <div className="floating-comments" ref={commentsRef}>
          {visibleComments.map((comment, index) => (
            <div
              key={comment.id}
              className="floating-comment"
              style={{
                color: comment.color,
                animationDelay: `${index * 0.1}s`,
                top: `${20 + (index % 5) * 20}%`,
              }}
              onClick={() => {
                if (comment.positionX !== undefined && comment.positionY !== undefined) {
                  onCommentAnchor?.(comment.positionX, comment.positionY);
                }
              }}
            >
              <span className="comment-author">{comment.playerName}:</span>
              {comment.content}
              {comment.positionX !== undefined && (
                <span className="anchor-indicator">📍</span>
              )}
            </div>
          ))}
        </div>
      )}

      <div className="comment-input-area">
        {!showInput ? (
          <button
            className="toggle-input-button"
            onClick={() => setShowInput(true)}
          >
            💬 发送弹幕
          </button>
        ) : (
          <div className="comment-input-box">
            <div className="input-header">
              <span className="input-title">发送战术点评</span>
              <button className="close-button" onClick={() => {
                setShowInput(false);
                setAnchorMode(false);
                setAnchorPosition(null);
              }}>×</button>
            </div>

            <textarea
              className="comment-textarea"
              value={newComment}
              onChange={(e) => setNewComment(e.target.value)}
              onKeyDown={handleKeyPress}
              placeholder="输入弹幕内容（Enter发送，Esc取消）..."
              maxLength={500}
              autoFocus
            />

            <div className="input-tools">
              <div className="color-picker">
                {colors.map(color => (
                  <button
                    key={color}
                    className={`color-option ${commentColor === color ? 'selected' : ''}`}
                    style={{ backgroundColor: color }}
                    onClick={() => setCommentColor(color)}
                  />
                ))}
              </div>

              <button
                className={`anchor-button ${anchorMode ? 'active' : ''} ${anchorPosition ? 'anchored' : ''}`}
                onClick={() => {
                  if (anchorPosition) {
                    setAnchorPosition(null);
                  } else {
                    setAnchorMode(!anchorMode);
                  }
                }}
                title={anchorMode ? '点击地图选择锚点位置' : anchorPosition ? '清除锚点' : '锚定到地图坐标'}
              >
                📍 {anchorPosition ? `(${anchorPosition.x}, ${anchorPosition.y})` : '锚点'}
              </button>

              <button
                className="send-button"
                onClick={handleSendComment}
                disabled={!newComment.trim()}
              >
                发送
              </button>
            </div>

            {anchorMode && (
              <div className="anchor-hint">
                👆 点击地图上的位置来锚定弹幕
              </div>
            )}
          </div>
        )}
      </div>

      <div className="comments-sidebar">
        <div className="sidebar-header">
          <span className="sidebar-title">战术点评</span>
          <span className="comment-count">{comments.length}</span>
        </div>

        <div className="comments-list">
          {comments.length === 0 ? (
            <div className="no-comments">暂无弹幕</div>
          ) : (
            comments.slice().reverse().map(comment => (
              <div key={comment.id} className="comment-item">
                <div className="comment-header">
                  <span className="comment-author" style={{ color: comment.color }}>
                    {comment.playerName}
                  </span>
                  <span className="comment-time">R{comment.turnNumber}</span>
                </div>
                <div className="comment-content">{comment.content}</div>
                <div className="comment-footer">
                  {comment.positionX !== undefined && (
                    <button
                      className="goto-anchor-button"
                      onClick={() => onCommentAnchor?.(comment.positionX!, comment.positionY!)}
                    >
                      📍 跳转
                    </button>
                  )}
                  <button
                    className="like-button"
                    onClick={() => handleLike(comment.id)}
                  >
                    ❤️ {comment.likes}
                  </button>
                </div>
              </div>
            ))
          )}
        </div>
      </div>
    </div>
  );
};

export default BulletCommentSystem;
