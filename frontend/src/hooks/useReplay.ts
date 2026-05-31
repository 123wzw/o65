import { useCallback } from 'react';
import { useDispatch, useSelector } from 'react-redux';
import type { AppDispatch, AppRootState, PlaybackSpeed } from '@/types';
import {
  loadReplay,
  togglePlay,
  pause,
  play,
  stop,
  setSpeed,
  seekTo,
  jumpToEvent,
  goToStart,
  goToEnd,
  stepForward,
  stepBackward,
  clearReplay,
} from '@/store/slices/replaySlice';
import { ReplayService } from '@/services';

export const useReplay = (gameId?: string) => {
  const dispatch = useDispatch<AppDispatch>();
  const replayState = useSelector((state: AppRootState) => state.replay);

  const loadReplayData = useCallback(async (replayId: string) => {
    try {
      const data = await ReplayService.loadReplay(replayId);
      dispatch(loadReplay(data));
      return data;
    } catch (error) {
      console.error('加载回放失败:', error);
      throw error;
    }
  }, [dispatch]);

  const loadGameReplay = useCallback(async () => {
    if (!gameId) return;
    try {
      const data = await ReplayService.loadReplay(gameId);
      dispatch(loadReplay(data));
      return data;
    } catch (error) {
      console.error('加载游戏回放失败:', error);
      throw error;
    }
  }, [gameId, dispatch]);

  const exportReplay = useCallback(() => {
    return ReplayService.exportReplay();
  }, []);

  const togglePlayback = useCallback(() => {
    dispatch(togglePlay());
  }, [dispatch]);

  const pausePlayback = useCallback(() => {
    dispatch(pause());
  }, [dispatch]);

  const startPlayback = useCallback(() => {
    dispatch(play());
  }, [dispatch]);

  const stopPlayback = useCallback(() => {
    dispatch(stop());
  }, [dispatch]);

  const setPlaybackSpeed = useCallback((speed: PlaybackSpeed) => {
    dispatch(setSpeed(speed));
  }, [dispatch]);

  const seekToTime = useCallback((time: number) => {
    dispatch(seekTo(time));
  }, [dispatch]);

  const jumpToEventById = useCallback((eventId: string) => {
    dispatch(jumpToEvent(eventId));
  }, [dispatch]);

  const goToBeginning = useCallback(() => {
    dispatch(goToStart());
  }, [dispatch]);

  const goToFinal = useCallback(() => {
    dispatch(goToEnd());
  }, [dispatch]);

  const nextFrame = useCallback(() => {
    dispatch(stepForward());
  }, [dispatch]);

  const previousFrame = useCallback(() => {
    dispatch(stepBackward());
  }, [dispatch]);

  const clear = useCallback(() => {
    dispatch(clearReplay());
  }, [dispatch]);

  return {
    ...replayState,
    loadReplayData,
    loadGameReplay,
    exportReplay,
    togglePlayback,
    pausePlayback,
    startPlayback,
    stopPlayback,
    setPlaybackSpeed,
    seekToTime,
    jumpToEvent: jumpToEventById,
    goToBeginning,
    goToFinal,
    nextFrame,
    previousFrame,
    clear,
  };
};
