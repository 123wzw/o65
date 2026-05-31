export interface ChatMessage {
  id: string;
  senderId: string;
  senderName: string;
  content: string;
  timestamp: number;
  channel: ChatChannel;
  targetPlayerId?: string;
  isSystem: boolean;
}

export type ChatChannel = 'all' | 'team' | 'whisper';

export interface ChatState {
  messages: ChatMessage[];
  activeChannel: ChatChannel;
  unreadCounts: Record<ChatChannel, number>;
  isTyping: string[];
}
