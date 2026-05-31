import { createSlice, PayloadAction } from '@reduxjs/toolkit';
import type { ReplayState, ReplayData, ReplayEvent, ReplayMarker, ReplayKeyFrame, PlaybackSpeed } from '@/types';

const initialState: ReplayState = {
  isPlaying: false,
  isPaused: false,
  currentTime: 0,
  duration: 0,
  speed: 1,
  currentEventIndex: 0,
  events: [],
  keyFrames: [],
  activeMarkers: [],
  currentKeyFrameIndex: -1,
};

const replaySlice = createSlice({
  name: 'replay',
  initialState,
  reducers: {
    loadReplay: (state, action: PayloadAction<ReplayData>) => {
      const data = action.payload;
      state.isPlaying = false;
      state.isPaused = false;
      state.currentTime = 0;
      state.duration = data.duration;
      state.speed = 1;
      state.currentEventIndex = 0;
      state.currentKeyFrameIndex = -1;
      state.events = data.events;
      state.keyFrames = data.keyFrames;
      state.activeMarkers = data.activeMarkers;
    },
    play: (state) => {
      state.isPlaying = true;
      state.isPaused = false;
    },
    pause: (state) => {
      state.isPlaying = false;
      state.isPaused = true;
    },
    togglePlay: (state) => {
      if (state.isPlaying) {
        state.isPlaying = false;
        state.isPaused = true;
      } else {
        state.isPlaying = true;
        state.isPaused = false;
      }
    },
    stop: (state) => {
      state.isPlaying = false;
      state.isPaused = false;
      state.currentTime = 0;
      state.currentEventIndex = 0;
      state.currentKeyFrameIndex = -1;
    },
    setSpeed: (state, action: PayloadAction<PlaybackSpeed>) => {
      state.speed = action.payload;
    },
    seekTo: (state, action: PayloadAction<number>) => {
      state.currentTime = Math.max(0, Math.min(action.payload, state.duration));
      if (state.keyFrames.length > 0) {
        let nearestIndex = 0;
        let minDiff = Math.abs(state.keyFrames[0].timestamp - state.currentTime);
        for (let i = 1; i < state.keyFrames.length; i++) {
          const diff = Math.abs(state.keyFrames[i].timestamp - state.currentTime);
          if (diff < minDiff) {
            minDiff = diff;
            nearestIndex = i;
          }
        }
        state.currentKeyFrameIndex = nearestIndex;
        state.currentEventIndex = state.keyFrames[nearestIndex].eventIndex;
      }
    },
    jumpToEvent: (state, action: PayloadAction<string>) => {
      const index = state.keyFrames.findIndex((kf: ReplayKeyFrame) => kf.id === action.payload);
      if (index !== -1) {
        state.currentKeyFrameIndex = index;
        state.currentTime = state.keyFrames[index].timestamp;
        state.currentEventIndex = state.keyFrames[index].eventIndex;
      }
    },
    goToStart: (state) => {
      state.currentTime = 0;
      state.currentEventIndex = 0;
      state.currentKeyFrameIndex = -1;
      if (state.keyFrames.length > 0) {
        state.currentKeyFrameIndex = 0;
      }
    },
    goToEnd: (state) => {
      state.currentTime = state.duration;
      if (state.keyFrames.length > 0) {
        state.currentKeyFrameIndex = state.keyFrames.length - 1;
        state.currentEventIndex = state.keyFrames[state.keyFrames.length - 1].eventIndex;
      }
    },
    stepForward: (state) => {
      if (state.currentKeyFrameIndex < state.keyFrames.length - 1) {
        state.currentKeyFrameIndex++;
        state.currentTime = state.keyFrames[state.currentKeyFrameIndex].timestamp;
        state.currentEventIndex = state.keyFrames[state.currentKeyFrameIndex].eventIndex;
      }
    },
    stepBackward: (state) => {
      if (state.currentKeyFrameIndex > 0) {
        state.currentKeyFrameIndex--;
        state.currentTime = state.keyFrames[state.currentKeyFrameIndex].timestamp;
        state.currentEventIndex = state.keyFrames[state.currentKeyFrameIndex].eventIndex;
      }
    },
    clearReplay: () => initialState,
    setCurrentTime: (state, action: PayloadAction<number>) => {
      state.currentTime = action.payload;
    },
    setDuration: (state, action: PayloadAction<number>) => {
      state.duration = action.payload;
    },
    setCurrentEventIndex: (state, action: PayloadAction<number>) => {
      state.currentEventIndex = action.payload;
    },
    setEvents: (state, action: PayloadAction<ReplayEvent[]>) => {
      state.events = action.payload;
    },
    setKeyFrames: (state, action: PayloadAction<ReplayKeyFrame[]>) => {
      state.keyFrames = action.payload;
    },
    setActiveMarkers: (state, action: PayloadAction<ReplayMarker[]>) => {
      state.activeMarkers = action.payload;
    },
    addMarker: (state, action: PayloadAction<ReplayMarker>) => {
      state.activeMarkers.push(action.payload);
    },
    removeMarker: (state, action: PayloadAction<string>) => {
      state.activeMarkers = state.activeMarkers.filter((m: ReplayMarker) => m.id !== action.payload);
    },
    jumpToMarker: (state, action: PayloadAction<ReplayMarker>) => {
      state.currentTime = action.payload.timestamp;
      state.currentEventIndex = action.payload.eventIndex;
    },
    fastForward: (state) => {
      state.currentTime = Math.min(state.currentTime + 10000, state.duration);
    },
    rewind: (state) => {
      state.currentTime = Math.max(state.currentTime - 10000, 0);
    },
    resetReplayState: () => initialState,
  },
});

export const {
  loadReplay,
  play,
  pause,
  togglePlay,
  stop,
  setSpeed,
  seekTo,
  jumpToEvent,
  goToStart,
  goToEnd,
  stepForward,
  stepBackward,
  clearReplay,
  setCurrentTime,
  setDuration,
  setCurrentEventIndex,
  setEvents,
  setKeyFrames,
  setActiveMarkers,
  addMarker,
  removeMarker,
  jumpToMarker,
  fastForward,
  rewind,
  resetReplayState,
} = replaySlice.actions;

export default replaySlice.reducer;
