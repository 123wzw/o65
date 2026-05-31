import { createSlice, PayloadAction } from '@reduxjs/toolkit';
import type { WebSocketState } from '@/types';

const initialState: WebSocketState = {
  isConnected: false,
  isConnecting: false,
  reconnectAttempts: 0,
  lastError: null,
  latency: 0,
};

const websocketSlice = createSlice({
  name: 'websocket',
  initialState,
  reducers: {
    connecting: (state) => {
      state.isConnecting = true;
      state.lastError = null;
    },
    connected: (state) => {
      state.isConnected = true;
      state.isConnecting = false;
      state.reconnectAttempts = 0;
      state.lastError = null;
    },
    disconnected: (state) => {
      state.isConnected = false;
      state.isConnecting = false;
    },
    connectionError: (state, action: PayloadAction<string>) => {
      state.isConnected = false;
      state.isConnecting = false;
      state.lastError = action.payload;
    },
    reconnectAttempt: (state) => {
      state.reconnectAttempts++;
      state.isConnecting = true;
    },
    setLatency: (state, action: PayloadAction<number>) => {
      state.latency = action.payload;
    },
    resetWebSocketState: () => initialState,
  },
});

export const {
  connecting,
  connected,
  disconnected,
  connectionError,
  reconnectAttempt,
  setLatency,
  resetWebSocketState,
} = websocketSlice.actions;

export {
  connected as setConnected,
  disconnected as setDisconnected,
  connectionError as setError,
};

export default websocketSlice.reducer;
