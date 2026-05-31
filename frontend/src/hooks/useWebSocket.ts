import { useEffect, useCallback, useRef } from 'react';
import { useDispatch, useSelector } from 'react-redux';
import type { AppDispatch, AppRootState } from '@/types';
import { WebSocketService } from '@/services';
import { setConnected, setDisconnected, setError } from '@/store/slices/websocketSlice';

interface UseWebSocketOptions {
  autoConnect?: boolean;
  gameId?: string;
}

export const useWebSocket = ({ autoConnect = true }: UseWebSocketOptions = {}) => {
  const dispatch = useDispatch<AppDispatch>();
  const wsRef = useRef<WebSocketService | null>(null);
  const isConnected = useSelector((state: AppRootState) => state.websocket.isConnected);
  const reconnectAttempts = useSelector((state: AppRootState) => state.websocket.reconnectAttempts);
  const lastError = useSelector((state: AppRootState) => state.websocket.lastError);
  const subscriptionsRef = useRef<Map<string, string>>(new Map());
  const unsubscribeConnectRef = useRef<(() => void) | null>(null);
  const unsubscribeDisconnectRef = useRef<(() => void) | null>(null);

  useEffect(() => {
    if (!autoConnect) return;

    wsRef.current = WebSocketService.getInstance();

    const connectHandler = () => {
      dispatch(setConnected());
    };

    const disconnectHandler = () => {
      dispatch(setDisconnected());
    };

    const errorHandler = (err: string) => {
      dispatch(setError(err));
    };

    unsubscribeConnectRef.current = wsRef.current.onConnect(connectHandler);
    unsubscribeDisconnectRef.current = wsRef.current.onDisconnect(disconnectHandler);

    wsRef.current.connect().catch(console.error);

    return () => {
      subscriptionsRef.current.forEach((subId) => {
        wsRef.current?.unsubscribe(subId);
      });
      subscriptionsRef.current.clear();
      unsubscribeConnectRef.current?.();
      unsubscribeDisconnectRef.current?.();
      wsRef.current?.disconnect();
    };
  }, [autoConnect, dispatch]);

  const subscribe = useCallback((destination: string, callback: (message: any) => void) => {
    if (!wsRef.current) return () => {};

    const subId = wsRef.current.subscribe(destination, callback);
    subscriptionsRef.current.set(destination, subId);

    return () => {
      wsRef.current?.unsubscribe(subId);
      subscriptionsRef.current.delete(destination);
    };
  }, []);

  const send = useCallback((message: any) => {
    if (!wsRef.current) return;
    wsRef.current.send(message);
  }, []);

  const sendChatMessage = useCallback((gameId: string, content: string, channel: string = 'all') => {
    if (!wsRef.current) return;
    wsRef.current.sendChatMessage(gameId, content, channel);
  }, []);

  return {
    isConnected,
    reconnectAttempts,
    error: lastError,
    subscribe,
    send,
    sendChatMessage,
  };
};
