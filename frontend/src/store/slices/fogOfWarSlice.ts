import { createSlice, PayloadAction } from '@reduxjs/toolkit';
import type { FogOfWarState, FogOfWarTile } from '@/types';

interface FogOfWarSliceState {
  fogState: FogOfWarState | null;
  isLoading: boolean;
  error: string | null;
}

const initialState: FogOfWarSliceState = {
  fogState: null,
  isLoading: false,
  error: null,
};

const fogOfWarSlice = createSlice({
  name: 'fogOfWar',
  initialState,
  reducers: {
    setLoading: (state, action: PayloadAction<boolean>) => {
      state.isLoading = action.payload;
    },
    setError: (state, action: PayloadAction<string | null>) => {
      state.error = action.payload;
    },
    setFogState: (state, action: PayloadAction<FogOfWarState | null>) => {
      state.fogState = action.payload;
    },
    updateFogTile: (state, action: PayloadAction<FogOfWarTile>) => {
      if (state.fogState) {
        const { x, y } = action.payload;
        if (state.fogState.tiles[y] && state.fogState.tiles[y][x]) {
          state.fogState.tiles[y][x] = action.payload;
        }
      }
    },
    updateFogTiles: (state, action: PayloadAction<FogOfWarTile[]>) => {
      if (state.fogState) {
        action.payload.forEach(tile => {
          if (state.fogState?.tiles[tile.y] && state.fogState.tiles[tile.y][tile.x]) {
            state.fogState.tiles[tile.y][tile.x] = tile;
          }
        });
      }
    },
    resetFogOfWarState: () => initialState,
  },
});

export const {
  setLoading,
  setError,
  setFogState,
  updateFogTile,
  updateFogTiles,
  resetFogOfWarState,
} = fogOfWarSlice.actions;

export default fogOfWarSlice.reducer;
