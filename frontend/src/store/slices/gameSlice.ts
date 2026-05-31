import { createSlice, PayloadAction, createAsyncThunk } from '@reduxjs/toolkit';
import type { GameStoreState, GameState, GameRoom } from '@/types';
import { GameService } from '@/services';

const initialState: GameStoreState = {
  currentGame: null,
  rooms: [],
  isLoading: false,
  error: null,
  selectedUnitId: null,
  highlightedTiles: [],
};

const gameSlice = createSlice({
  name: 'game',
  initialState,
  reducers: {
    setLoading: (state, action: PayloadAction<boolean>) => {
      state.isLoading = action.payload;
    },
    setError: (state, action: PayloadAction<string | null>) => {
      state.error = action.payload;
    },
    setRooms: (state, action: PayloadAction<GameRoom[]>) => {
      state.rooms = action.payload;
    },
    addRoom: (state, action: PayloadAction<GameRoom>) => {
      state.rooms.push(action.payload);
    },
    updateRoom: (state, action: PayloadAction<GameRoom>) => {
      const index = state.rooms.findIndex((r: GameRoom) => r.id === action.payload.id);
      if (index !== -1) {
        state.rooms[index] = action.payload;
      }
    },
    removeRoom: (state, action: PayloadAction<string>) => {
      state.rooms = state.rooms.filter((r: GameRoom) => r.id !== action.payload);
    },
    setGameState: (state, action: PayloadAction<GameState | null>) => {
      state.currentGame = action.payload;
    },
    updateGameState: (state, action: PayloadAction<Partial<GameState>>) => {
      if (state.currentGame) {
        state.currentGame = { ...state.currentGame, ...action.payload };
      }
    },
    selectUnit: (state, action: PayloadAction<string | null>) => {
      state.selectedUnitId = action.payload;
    },
    setHighlightedTiles: (
      state,
      action: PayloadAction<{ x: number; y: number; type: 'move' | 'attack' | 'vision' }[]>
    ) => {
      state.highlightedTiles = action.payload;
    },
    clearHighlightedTiles: (state) => {
      state.highlightedTiles = [];
    },
    resetGameState: () => initialState,
  },
});

export const {
  setLoading,
  setError,
  setRooms,
  addRoom,
  updateRoom,
  removeRoom,
  setGameState,
  updateGameState,
  selectUnit,
  setHighlightedTiles,
  clearHighlightedTiles,
  resetGameState,
} = gameSlice.actions;

export const fetchGameState = createAsyncThunk<GameState, string, { rejectValue: string }>(
  'game/fetchGameState',
  async (gameId: string, { rejectWithValue }) => {
    try {
      const gameState = await GameService.getGameState(gameId);
      return gameState;
    } catch (error) {
      const message = error instanceof Error ? error.message : 'Failed to fetch game state';
      return rejectWithValue(message);
    }
  }
);

const gameSliceWithThunks = gameSlice;

export default gameSliceWithThunks.reducer;
