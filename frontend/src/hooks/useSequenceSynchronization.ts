import { useEffect, useCallback, useRef } from 'react';
import { useDispatch } from 'react-redux';
import type { AppDispatch } from '@/store';
import { WebSocketService } from '@/services';
import { fetchGameState } from '@/store/slices/gameSlice';

interface SequenceSynchronizationOptions {
  gameId: string | null;
  enabled?: boolean;
  onResyncStart?: () => void;
  onResyncComplete?: () => void;
  onResyncFailed?: (error: Error) => void;
}

export function useSequenceSynchronization(options: SequenceSynchronizationOptions) {
  const { gameId, enabled = true, onResyncStart, onResyncComplete, onResyncFailed } = options;
  
  const dispatch = useDispatch<AppDispatch>();
  const isSyncingRef = useRef(false);
  const resyncAttemptsRef = useRef(0);
  const MAX_RESYNC_ATTEMPTS = 3;

  const handleSequenceError = useCallback(async (errorGameId: string, expected: number, actual: number) => {
    if (!enabled || !gameId || errorGameId !== gameId) return;
    if (isSyncingRef.current) return;
    if (resyncAttemptsRef.current >= MAX_RESYNC_ATTEMPTS) {
      console.error(`Max resync attempts (${MAX_RESYNC_ATTEMPTS}) reached for game ${gameId}`);
      onResyncFailed?.(new Error('Max resync attempts reached'));
      return;
    }

    console.warn(`Sequence mismatch for game ${gameId}: expected ${expected}, got ${actual}`);
    
    isSyncingRef.current = true;
    resyncAttemptsRef.current++;
    onResyncStart?.();

    try {
      await dispatch(fetchGameState(gameId)).unwrap();
      
      WebSocketService.getInstance().resetGameSequence(gameId);
      
      resyncAttemptsRef.current = 0;
      onResyncComplete?.();
      
      console.log(`Successfully resynced state for game ${gameId}`);
    } catch (error) {
      console.error(`Failed to resync state for game ${gameId}:`, error);
      onResyncFailed?.(error instanceof Error ? error : new Error('Unknown error'));
    } finally {
      isSyncingRef.current = false;
    }
  }, [gameId, enabled, dispatch, onResyncStart, onResyncComplete, onResyncFailed]);

  useEffect(() => {
    if (!enabled || !gameId) return;

    const unsubscribe = WebSocketService.getInstance().onSequenceError(handleSequenceError);
    resyncAttemptsRef.current = 0;

    return () => {
      unsubscribe();
      WebSocketService.getInstance().resetGameSequence(gameId);
    };
  }, [gameId, enabled, handleSequenceError]);

  const getCurrentSequence = useCallback(() => {
    if (!gameId) return { messageSequence: 0, eventSequence: 0 };
    return {
      messageSequence: WebSocketService.getInstance().getLastSequenceNumber(gameId),
      eventSequence: WebSocketService.getInstance().getLastEventSequenceNumber(gameId),
    };
  }, [gameId]);

  return {
    isSyncing: isSyncingRef.current,
    resyncAttempts: resyncAttemptsRef.current,
    getCurrentSequence,
    triggerManualResync: useCallback(() => {
      if (gameId) {
        handleSequenceError(gameId, 0, 0);
      }
    }, [gameId, handleSequenceError]),
  };
}
