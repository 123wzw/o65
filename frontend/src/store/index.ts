import { configureStore } from '@reduxjs/toolkit';
import gameReducer from './slices/gameSlice';
import unitsReducer from './slices/unitsSlice';
import playersReducer from './slices/playersSlice';
import chatReducer from './slices/chatSlice';
import replayReducer from './slices/replaySlice';
import fogOfWarReducer from './slices/fogOfWarSlice';
import websocketReducer from './slices/websocketSlice';
import uiReducer from './slices/uiSlice';
import type { AppRootState as AppRootStateType } from '@/types';

export const store = configureStore({
  reducer: {
    game: gameReducer,
    units: unitsReducer,
    players: playersReducer,
    chat: chatReducer,
    replay: replayReducer,
    fogOfWar: fogOfWarReducer,
    websocket: websocketReducer,
    ui: uiReducer,
  },
  middleware: (getDefaultMiddleware) =>
    getDefaultMiddleware({
      serializableCheck: {
        ignoredActions: ['game/setGameState', 'units/setUnits'],
        ignoredPaths: ['game.currentGame', 'units.units'],
      },
    }),
});

export type AppDispatch = typeof store.dispatch;
export type AppRootState = AppRootStateType;

export default store;
