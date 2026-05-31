import { createSlice, PayloadAction } from '@reduxjs/toolkit';
import type { PlayersStoreState, Player } from '@/types';

const initialState: PlayersStoreState = {
  currentPlayer: null,
  players: [],
  isLoading: false,
  error: null,
};

const playersSlice = createSlice({
  name: 'players',
  initialState,
  reducers: {
    setLoading: (state, action: PayloadAction<boolean>) => {
      state.isLoading = action.payload;
    },
    setError: (state, action: PayloadAction<string | null>) => {
      state.error = action.payload;
    },
    setCurrentPlayer: (state, action: PayloadAction<Player | null>) => {
      state.currentPlayer = action.payload;
    },
    updateCurrentPlayer: (state, action: PayloadAction<Partial<Player>>) => {
      if (state.currentPlayer) {
        state.currentPlayer = { ...state.currentPlayer, ...action.payload };
      }
    },
    setPlayers: (state, action: PayloadAction<Player[]>) => {
      state.players = action.payload;
    },
    addPlayer: (state, action: PayloadAction<Player>) => {
      state.players.push(action.payload);
    },
    updatePlayer: (state, action: PayloadAction<Player>) => {
      const index = state.players.findIndex((p: Player) => p.id === action.payload.id);
      if (index !== -1) {
        state.players[index] = action.payload;
      }
    },
    removePlayer: (state, action: PayloadAction<string>) => {
      state.players = state.players.filter(p => p.id !== action.payload);
    },
    resetPlayersState: () => initialState,
  },
});

export const {
  setLoading,
  setError,
  setCurrentPlayer,
  updateCurrentPlayer,
  setPlayers,
  addPlayer,
  updatePlayer,
  removePlayer,
  resetPlayersState,
} = playersSlice.actions;

export default playersSlice.reducer;
