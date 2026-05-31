import { createSlice, PayloadAction } from '@reduxjs/toolkit';
import type { ChatState, ChatMessage, ChatChannel } from '@/types';

const initialState: ChatState = {
  messages: [],
  activeChannel: 'all',
  unreadCounts: {
    all: 0,
    team: 0,
    whisper: 0,
  },
  isTyping: [],
};

const chatSlice = createSlice({
  name: 'chat',
  initialState,
  reducers: {
    addMessage: (state, action: PayloadAction<ChatMessage>) => {
      state.messages.push(action.payload);
      if (action.payload.channel !== state.activeChannel) {
        state.unreadCounts[action.payload.channel]++;
      }
    },
    addMessages: (state, action: PayloadAction<ChatMessage[]>) => {
      state.messages.push(...action.payload);
    },
    setActiveChannel: (state, action: PayloadAction<ChatChannel>) => {
      state.activeChannel = action.payload;
      state.unreadCounts[action.payload] = 0;
    },
    clearUnreadCount: (state, action: PayloadAction<ChatChannel>) => {
      state.unreadCounts[action.payload] = 0;
    },
    addTypingUser: (state, action: PayloadAction<string>) => {
      if (!state.isTyping.includes(action.payload)) {
        state.isTyping.push(action.payload);
      }
    },
    removeTypingUser: (state, action: PayloadAction<string>) => {
      state.isTyping = state.isTyping.filter(id => id !== action.payload);
    },
    clearMessages: (state) => {
      state.messages = [];
    },
    resetChatState: () => initialState,
  },
});

export const {
  addMessage,
  addMessages,
  setActiveChannel,
  clearUnreadCount,
  addTypingUser,
  removeTypingUser,
  clearMessages,
  resetChatState,
} = chatSlice.actions;

export default chatSlice.reducer;
