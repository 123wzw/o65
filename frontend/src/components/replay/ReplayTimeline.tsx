import React, { useCallback, useRef, useState, useEffect } from 'react';
import type { ReplayMarker, TimelineEvent } from '@/types';
import './ReplayTimeline.css';

interface ReplayTimelineProps {
  currentTime: number;
  duration: number;
  events: TimelineEvent[];
  markers: ReplayMarker[];
  isPlaying: boolean;
  onSeek: (time: number) => void;
  onTogglePlay: () => void;
  onJumpToEvent: (eventId: string) => void;
}

const ReplayTimeline: React.FC<ReplayTimelineProps> = ({
  currentTime,
  duration,
  events,
  markers,
  isPlaying,
  onSeek,
  onTogglePlay,
  onJumpToEvent,
}) => {
  const timelineRef = useRef<HTMLDivElement>(null);
  const [isDragging, setIsDragging] = useState(false);
  const [hoveredEvent, setHoveredEvent] = useState<TimelineEvent | null>(null);
  const [hoverPosition, setHoverPosition] = useState({ x: 0, y: 0 });

  const progress = duration > 0 ? (currentTime / duration) * 100 : 0;

  const formatTime = (ms: number): string => {
    const seconds = Math.floor(ms / 1000);
    const minutes = Math.floor(seconds / 60);
    const secs = seconds % 60;
    return `${minutes}:${secs.toString().padStart(2, '0')}`;
  };

  const getEventColor = (category: string): string => {
    const colors: Record<string, string> = {
      COMBAT: '#ef4444',
      STRATEGIC: '#f59e0b',
      VICTORY: '#22c55e',
      OTHER: '#6b7280',
    };
    return colors[category] || colors.OTHER;
  };

  const handleTimelineClick = useCallback((e: React.MouseEvent<HTMLDivElement>) => {
    if (!timelineRef.current) return;
    const rect = timelineRef.current.getBoundingClientRect();
    const x = e.clientX - rect.left;
    const percentage = Math.max(0, Math.min(1, x / rect.width));
    onSeek(percentage * duration);
  }, [duration, onSeek]);

  const handleMouseDown = useCallback((e: React.MouseEvent<HTMLDivElement>) => {
    e.preventDefault();
    setIsDragging(true);
    handleTimelineClick(e);
  }, [handleTimelineClick]);

  const handleMouseMove = useCallback((e: React.MouseEvent<HTMLDivElement>) => {
    if (!timelineRef.current) return;
    const rect = timelineRef.current.getBoundingClientRect();
    const x = e.clientX - rect.left;
    const percentage = Math.max(0, Math.min(1, x / rect.width));
    const time = percentage * duration;

    const hovered = events.find(event => {
      const eventPos = (event.time / duration) * 100;
      return Math.abs((time / duration) * 100 - eventPos) < 1;
    });

    if (hovered) {
      setHoveredEvent(hovered);
      setHoverPosition({ x: e.clientX, y: e.clientY });
    } else {
      setHoveredEvent(null);
    }

    if (isDragging) {
      onSeek(time);
    }
  }, [isDragging, duration, events, onSeek]);

  const handleMouseUp = useCallback(() => {
    setIsDragging(false);
  }, []);

  useEffect(() => {
    if (isDragging) {
      const handleGlobalMouseUp = () => setIsDragging(false);
      window.addEventListener('mouseup', handleGlobalMouseUp);
      return () => window.removeEventListener('mouseup', handleGlobalMouseUp);
    }
  }, [isDragging]);

  return (
    <div className="replay-timeline">
      <div className="timeline-header">
        <button
          className="play-pause-button"
          onClick={onTogglePlay}
        >
          {isPlaying ? '⏸' : '▶'}
        </button>
        <div className="time-display">
          {formatTime(currentTime)} / {formatTime(duration)}
        </div>
        <div className="timeline-controls">
          <button onClick={() => onSeek(Math.max(0, currentTime - 5000))}>-5s</button>
          <button onClick={() => onSeek(Math.min(duration, currentTime + 5000))}>+5s</button>
        </div>
      </div>

      <div
        ref={timelineRef}
        className="timeline-track"
        onClick={handleTimelineClick}
        onMouseDown={handleMouseDown}
        onMouseMove={handleMouseMove}
        onMouseUp={handleMouseUp}
      >
        <div className="timeline-progress" style={{ width: `${progress}%` }} />
        
        {events.map(event => {
          const eventPos = (event.time / duration) * 100;
          const markerSize = Math.min(12, 6 + event.importance * 2);
          return (
            <div
              key={event.id}
              className="timeline-event-marker"
              style={{
                left: `${eventPos}%`,
                backgroundColor: getEventColor(event.category),
                width: `${markerSize}px`,
                height: `${markerSize}px`,
                boxShadow: event.importance >= 3 ? `0 0 8px ${getEventColor(event.category)}` : 'none',
              }}
              onClick={(e) => {
                e.stopPropagation();
                onJumpToEvent(event.id);
              }}
              title={`${event.label} (回合 ${event.turnNumber})`}
            />
          );
        })}

        <div
          className="timeline-scrubber"
          style={{ left: `${progress}%` }}
        >
          <div className="scrubber-handle" />
        </div>
      </div>

      <div className="timeline-ticks">
        {[0, 0.25, 0.5, 0.75, 1].map(ratio => (
          <div key={ratio} className="tick" style={{ left: `${ratio * 100}%` }}>
            <span>{formatTime(duration * ratio)}</span>
          </div>
        ))}
      </div>

      {hoveredEvent && (
        <div
          className="event-tooltip"
          style={{
            left: hoverPosition.x,
            top: hoverPosition.y - 60,
          }}
        >
          <div className="tooltip-title">{hoveredEvent.label}</div>
          <div className="tooltip-time">时间: {formatTime(hoveredEvent.time)}</div>
          <div className="tooltip-turn">回合: {hoveredEvent.turnNumber}</div>
        </div>
      )}

      {events.length > 0 && (
        <div className="timeline-events-list">
          <div className="events-list-title">关键事件</div>
          <div className="events-scroll">
            {events.filter(e => e.importance >= 2).map(event => (
              <div
                key={event.id}
                className="event-list-item"
                onClick={() => onJumpToEvent(event.id)}
              >
                <span
                  className="event-category-dot"
                  style={{ backgroundColor: getEventColor(event.category) }}
                />
                <span className="event-time">{formatTime(event.time)}</span>
                <span className="event-label">{event.label}</span>
                <span className="event-turn">R{event.turnNumber}</span>
              </div>
            ))}
          </div>
        </div>
      )}
    </div>
  );
};

export default ReplayTimeline;
