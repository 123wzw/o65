import React from 'react';
import { useDispatch, useSelector } from 'react-redux';
import type { AppDispatch, AppRootState, PlaybackSpeed } from '@/types';
import {
  togglePlay,
  setSpeed,
  seekTo,
  jumpToEvent,
  goToStart,
  goToEnd,
  stepForward,
  stepBackward,
} from '@/store/slices/replaySlice';
import { formatTime } from '@/utils';

export const ReplayControls: React.FC = () => {
  const dispatch = useDispatch<AppDispatch>();
  const {
    isPlaying,
    isPaused,
    currentTime,
    duration,
    speed,
    keyFrames,
    currentKeyFrameIndex,
  } = useSelector((state: AppRootState) => state.replay);

  const progress = duration > 0 ? (currentTime / duration) * 100 : 0;
  const speeds = [0.5, 1, 2, 4] as const;

  const handleSeek = (e: React.ChangeEvent<HTMLInputElement>) => {
    const value = parseFloat(e.target.value);
    const time = (value / 100) * duration;
    dispatch(seekTo(time));
  };

  const handleSpeedChange = (newSpeed: PlaybackSpeed) => {
    dispatch(setSpeed(newSpeed));
  };

  return (
    <div className="absolute bottom-0 left-0 right-0 bg-game-panel/95 border-t border-game-border px-4 py-3 backdrop-blur-sm">
      <div className="max-w-5xl mx-auto">
        <div className="flex items-center gap-4 mb-3">
          <button
            onClick={() => dispatch(goToStart())}
            className="p-2 text-game-text-muted hover:text-game-text transition-colors"
            title="跳到开始"
          >
            <svg className="w-5 h-5" fill="none" stroke="currentColor" viewBox="0 0 24 24">
              <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M11 19l-7-7 7-7m8 14l-7-7 7-7" />
            </svg>
          </button>
          <button
            onClick={() => dispatch(stepBackward())}
            className="p-2 text-game-text-muted hover:text-game-text transition-colors"
            title="上一帧"
          >
            <svg className="w-5 h-5" fill="none" stroke="currentColor" viewBox="0 0 24 24">
              <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M15 19l-7-7 7-7" />
            </svg>
          </button>
          <button
            onClick={() => dispatch(togglePlay())}
            className="p-3 bg-game-primary hover:bg-game-secondary text-white rounded-full transition-colors"
            title={isPlaying ? '暂停' : '播放'}
          >
            {isPlaying ? (
              <svg className="w-6 h-6" fill="currentColor" viewBox="0 0 24 24">
                <path d="M6 4h4v16H6V4zm8 0h4v16h-4V4z" />
              </svg>
            ) : (
              <svg className="w-6 h-6" fill="currentColor" viewBox="0 0 24 24">
                <path d="M8 5v14l11-7z" />
              </svg>
            )}
          </button>
          <button
            onClick={() => dispatch(stepForward())}
            className="p-2 text-game-text-muted hover:text-game-text transition-colors"
            title="下一帧"
          >
            <svg className="w-5 h-5" fill="none" stroke="currentColor" viewBox="0 0 24 24">
              <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M9 5l7 7-7 7" />
            </svg>
          </button>
          <button
            onClick={() => dispatch(goToEnd())}
            className="p-2 text-game-text-muted hover:text-game-text transition-colors"
            title="跳到结束"
          >
            <svg className="w-5 h-5" fill="none" stroke="currentColor" viewBox="0 0 24 24">
              <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M13 5l7 7-7 7M5 5l7 7-7 7" />
            </svg>
          </button>

          <div className="flex-1 mx-4">
            <div className="relative">
              <input
                type="range"
                min="0"
                max="100"
                value={progress}
                onChange={handleSeek}
                className="w-full h-2 bg-game-dark rounded-full appearance-none cursor-pointer"
                style={{
                  background: `linear-gradient(to right, #3b82f6 ${progress}%, #1f2937 ${progress}%)`,
                }}
              />
              <div className="absolute inset-0 flex items-center pointer-events-none">
                {keyFrames.map((frame, index) => {
                  const position = (frame.timestamp / duration) * 100;
                  const isCurrent = index === currentKeyFrameIndex;
                  return (
                    <button
                      key={frame.id}
                      className={`absolute w-3 h-3 rounded-full -translate-x-1/2 cursor-pointer transition-transform hover:scale-125 pointer-events-auto ${
                        isCurrent
                          ? 'bg-game-accent scale-125'
                          : 'bg-game-text-muted hover:bg-game-text'
                      }`}
                      style={{ left: `${position}%` }}
                      onClick={(e) => {
                        e.stopPropagation();
                        dispatch(jumpToEvent(frame.id));
                      }}
                      title={frame.description}
                    />
                  );
                })}
              </div>
            </div>
          </div>

          <div className="text-sm text-game-text font-mono min-w-[100px] text-center">
            {formatTime(currentTime)} / {formatTime(duration)}
          </div>

          <div className="flex items-center gap-1">
            {speeds.map(s => (
              <button
                key={s.toString()}
                onClick={() => handleSpeedChange(s as PlaybackSpeed)}
                className={`px-2 py-1 text-xs font-medium rounded transition-colors ${
                  speed === s
                    ? 'bg-game-primary text-white'
                    : 'text-game-text-muted hover:text-game-text hover:bg-game-dark'
                }`}
              >
                {s.toString()}x
              </button>
            ))}
          </div>
        </div>

        <div className="flex items-center justify-between text-xs text-game-text-muted">
          <div className="flex items-center gap-4">
            <span className="flex items-center gap-1">
              <span className="w-2 h-2 rounded-full bg-game-accent" />
              关键事件
            </span>
            <span className="flex items-center gap-1">
              <span className="w-2 h-2 rounded-full bg-game-primary" />
              当前进度
            </span>
          </div>
          <div>
            {currentKeyFrameIndex >= 0 && currentKeyFrameIndex < keyFrames.length && (
              <span>当前: {keyFrames[currentKeyFrameIndex].description}</span>
            )}
          </div>
        </div>
      </div>
    </div>
  );
};
