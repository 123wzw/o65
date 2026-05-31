import { createSlice, PayloadAction } from '@reduxjs/toolkit';
import type { UIStoreState } from '@/types';

const initialState: UIStoreState = {
  showChat: true,
  showPlayerList: true,
  showUnitInfo: true,
  showBattleLog: true,
  showSettings: false,
  isSidebarOpen: true,
  activeTab: 'units',
  sidebarCollapsed: false,
  zoomLevel: 1,
  panOffset: { x: 0, y: 0 },
  theme: 'dark',
  soundEnabled: true,
  musicEnabled: true,
};

const uiSlice = createSlice({
  name: 'ui',
  initialState,
  reducers: {
    toggleChat: (state) => {
      state.showChat = !state.showChat;
    },
    togglePlayerList: (state) => {
      state.showPlayerList = !state.showPlayerList;
    },
    toggleUnitInfo: (state) => {
      state.showUnitInfo = !state.showUnitInfo;
    },
    toggleBattleLog: (state) => {
      state.showBattleLog = !state.showBattleLog;
    },
    setActiveTab: (state, action: PayloadAction<string>) => {
      state.activeTab = action.payload;
    },
    toggleSidebar: (state) => {
      state.sidebarCollapsed = !state.sidebarCollapsed;
    },
    setZoomLevel: (state, action: PayloadAction<number>) => {
      state.zoomLevel = Math.max(0.25, Math.min(4, action.payload));
    },
    zoomIn: (state) => {
      state.zoomLevel = Math.min(4, state.zoomLevel + 0.25);
    },
    zoomOut: (state) => {
      state.zoomLevel = Math.max(0.25, state.zoomLevel - 0.25);
    },
    resetZoom: (state) => {
      state.zoomLevel = 1;
    },
    setPanOffset: (state, action: PayloadAction<{ x: number; y: number }>) => {
      state.panOffset = action.payload;
    },
    resetPan: (state) => {
      state.panOffset = { x: 0, y: 0 };
    },
    resetUIState: () => initialState,
  },
});

export const {
  toggleChat,
  togglePlayerList,
  toggleUnitInfo,
  toggleBattleLog,
  setActiveTab,
  toggleSidebar,
  setZoomLevel,
  zoomIn,
  zoomOut,
  resetZoom,
  setPanOffset,
  resetPan,
  resetUIState,
} = uiSlice.actions;

export default uiSlice.reducer;
