import { createSlice, PayloadAction } from '@reduxjs/toolkit';
import type { UnitsStoreState, Unit, UnitAnimation } from '@/types';

const initialState: UnitsStoreState = {
  units: [],
  animations: [],
  isLoading: false,
  error: null,
};

const unitsSlice = createSlice({
  name: 'units',
  initialState,
  reducers: {
    setLoading: (state, action: PayloadAction<boolean>) => {
      state.isLoading = action.payload;
    },
    setError: (state, action: PayloadAction<string | null>) => {
      state.error = action.payload;
    },
    setUnits: (state, action: PayloadAction<Unit[]>) => {
      state.units = action.payload;
    },
    addUnit: (state, action: PayloadAction<Unit>) => {
      state.units.push(action.payload);
    },
    updateUnit: (state, action: PayloadAction<Unit>) => {
      const index = state.units.findIndex(u => u.id === action.payload.id);
      if (index !== -1) {
        state.units[index] = action.payload;
      }
    },
    removeUnit: (state, action: PayloadAction<string>) => {
      state.units = state.units.filter((u: Unit) => u.id !== action.payload);
    },
    updateUnitPosition: (
      state,
      action: PayloadAction<{ unitId: string; position: { x: number; y: number } }>
    ) => {
      const unit = state.units.find((u: Unit) => u.id === action.payload.unitId);
      if (unit) {
        unit.position = action.payload.position;
      }
    },
    updateUnitHealth: (
      state,
      action: PayloadAction<{ unitId: string; health: number }>
    ) => {
      const unit = state.units.find((u: Unit) => u.id === action.payload.unitId);
      if (unit) {
        unit.health = action.payload.health;
      }
    },
    setUnitStatus: (
      state,
      action: PayloadAction<{ unitId: string; status: Unit['status'] }>
    ) => {
      const unit = state.units.find(u => u.id === action.payload.unitId);
      if (unit) {
        unit.status = action.payload.status;
      }
    },
    addAnimation: (state, action: PayloadAction<UnitAnimation>) => {
      state.animations.push(action.payload);
    },
    updateAnimation: (
      state,
      action: PayloadAction<{ animationId: string; progress: number }>
    ) => {
      const index = state.animations.findIndex(
        (a, i) => a.unitId + a.type + i === action.payload.animationId
      );
      if (index !== -1) {
        state.animations[index].progress = action.payload.progress;
      }
    },
    removeAnimation: (state, action: PayloadAction<string>) => {
      const index = state.animations.findIndex(
        (a: UnitAnimation, i: number) => a.unitId + a.type + i === action.payload
      );
      if (index !== -1) {
        state.animations.splice(index, 1);
      }
    },
    clearAnimations: (state) => {
      state.animations = [];
    },
    resetUnitsState: () => initialState,
  },
});

export const {
  setLoading,
  setError,
  setUnits,
  addUnit,
  updateUnit,
  removeUnit,
  updateUnitPosition,
  updateUnitHealth,
  setUnitStatus,
  addAnimation,
  updateAnimation,
  removeAnimation,
  clearAnimations,
  resetUnitsState,
} = unitsSlice.actions;

export default unitsSlice.reducer;
