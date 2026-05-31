import SockJS from 'sockjs-client';
import Stomp, { Client, Message } from 'stompjs';
import type {
  WebSocketConfig,
  WebSocketMessage,
  StompSubscription,
  OutgoingWebSocketMessage,
  MessageQueueItem,
  ChatMessageWrapper,
  GameStateUpdateMessage,
  GameEventMessage,
  UnitUpdateMessage,
} from '@/types';

const DEFAULT_CONFIG: WebSocketConfig = {
  url: '/ws/game',
  reconnectInterval: 3000,
  maxReconnectAttempts: 10,
  heartbeatInterval: 30000,
};

type MessageHandler = (message: WebSocketMessage) => void;

interface SequencedMessage {
  sequenceNumber?: number;
  eventSequenceNumber?: number;
  payload?: any;
  [key: string]: any;
}

interface GameSequenceState {
  lastProcessedSequence: number;
  lastProcessedEventSequence: number;
  messageBuffer: Map<number, SequencedMessage>;
  maxBufferSize: number;
}

export class WebSocketService {
  private static instance: WebSocketService;
  private config: WebSocketConfig;
  private stompClient: Client | null = null;
  private subscriptions: Map<string, StompSubscription> = new Map();
  private messageQueue: MessageQueueItem[] = [];
  private reconnectAttempts = 0;
  private heartbeatInterval: ReturnType<typeof setInterval> | null = null;
  private connectionHandlers: Set<() => void> = new Set();
  private disconnectionHandlers: Set<(error?: string) => void> = new Set();
  private globalMessageHandlers: Set<MessageHandler> = new Set();
  private isManualDisconnect = false;
  
  private gameSequenceStates: Map<string, GameSequenceState> = new Map();
  private sequenceErrorHandlers: Set<(gameId: string, expected: number, actual: number) => void> = new Set();
  private readonly DEFAULT_MAX_BUFFER_SIZE = 100;
  private readonly OUT_OF_ORDER_TIMEOUT = 100;

  private constructor(config?: Partial<WebSocketConfig>) {
    this.config = { ...DEFAULT_CONFIG, ...config };
  }

  static getInstance(config?: Partial<WebSocketConfig>): WebSocketService {
    if (!WebSocketService.instance) {
      WebSocketService.instance = new WebSocketService(config);
    }
    return WebSocketService.instance;
  }

  connect(): Promise<void> {
    return new Promise((resolve, reject) => {
      if (this.stompClient?.connected) {
        resolve();
        return;
      }

      this.isManualDisconnect = false;

      try {
        const socket = new SockJS(this.config.url);
        this.stompClient = Stomp.over(socket);
        this.stompClient.debug = () => {};

        this.stompClient.connect(
          {},
          () => {
            this.reconnectAttempts = 0;
            this.startHeartbeat();
            this.flushMessageQueue();
            this.connectionHandlers.forEach(handler => handler());
            resolve();
          },
          (error: unknown) => {
            const errorMessage = error instanceof Error ? error.message : String(error);
            this.handleConnectionError(errorMessage);
            reject(new Error(errorMessage));
          }
        );
      } catch (error) {
        const errorMessage = error instanceof Error ? error.message : String(error);
        reject(new Error(errorMessage));
      }
    });
  }

  subscribe(destination: string, callback: MessageHandler): string {
    const subscriptionId = `sub-${Date.now()}-${Math.random().toString(36).substr(2, 9)}`;
    
    const gameId = this.extractGameIdFromDestination(destination);
    
    const stompCallback = (message: Message) => {
      try {
        const parsedMessage: WebSocketMessage = JSON.parse(message.body);
        
        const sequencedMessage = parsedMessage as unknown as SequencedMessage;
        
        if (gameId && sequencedMessage.sequenceNumber !== undefined) {
          const result = this.processSequencedMessage(gameId, sequencedMessage, callback, parsedMessage);
          if (!result.shouldProcess) {
            if (result.buffered) return;
            this.triggerStateResync(gameId);
            return;
          }
        }
        
        callback(parsedMessage);
        this.globalMessageHandlers.forEach(handler => handler(parsedMessage));
      } catch (error) {
        console.error('Failed to parse WebSocket message:', error);
      }
    };

    if (this.stompClient?.connected) {
      const subId = `sub_${Date.now()}_${Math.random().toString(36).substr(2, 9)}`;
      const subscription = this.stompClient.subscribe(destination, stompCallback, {
        id: subId,
      });
      
      this.subscriptions.set(subId, {
        destination,
        id: subId,
        callback,
      });
      
      return subId;
    }

    return '';
  }

  unsubscribe(subscriptionId: string): void {
    const subscription = this.subscriptions.get(subscriptionId);
    if (subscription) {
      try {
        this.stompClient?.unsubscribe(subscriptionId);
      } catch (_) {
        // ignore
      }
      this.subscriptions.delete(subscriptionId);
    }
  }

  send(message: OutgoingWebSocketMessage): void {
    if (!this.stompClient?.connected) {
      this.queueMessage(message);
      return;
    }

    try {
      this.stompClient.send(
        message.destination,
        {},
        JSON.stringify(message.body)
      );
    } catch (error) {
      console.error('Failed to send WebSocket message:', error);
      this.queueMessage(message);
    }
  }

  sendChatMessage(gameId: string, content: string, channel: string): void {
    this.send({
      destination: `/app/game/${gameId}/chat`,
      body: { content, channel, timestamp: Date.now() },
    });
  }

  onConnect(handler: () => void): () => void {
    this.connectionHandlers.add(handler);
    return () => this.connectionHandlers.delete(handler);
  }

  onDisconnect(handler: (error?: string) => void): () => void {
    this.disconnectionHandlers.add(handler);
    return () => this.disconnectionHandlers.delete(handler);
  }

  onMessage(handler: MessageHandler): () => void {
    this.globalMessageHandlers.add(handler);
    return () => this.globalMessageHandlers.delete(handler);
  }

  isConnected(): boolean {
    return this.stompClient?.connected ?? false;
  }

  private queueMessage(message: OutgoingWebSocketMessage): void {
    this.messageQueue.push({
      message,
      timestamp: Date.now(),
      retryCount: 0,
    });
  }

  private flushMessageQueue(): void {
    const queue = [...this.messageQueue];
    this.messageQueue = [];
    
    queue.forEach(item => {
      if (this.stompClient?.connected) {
        this.send(item.message);
      } else {
        this.messageQueue.push(item);
      }
    });
  }

  private handleConnectionError(error: string): void {
    this.stopHeartbeat();
    this.disconnectionHandlers.forEach(handler => handler(error));
    
    if (!this.isManualDisconnect && this.reconnectAttempts < this.config.maxReconnectAttempts) {
      this.reconnectAttempts++;
      setTimeout(() => {
        this.connect().catch(() => {
          // Reconnection failure handled by error handler
        });
      }, this.config.reconnectInterval);
    }
  }

  private startHeartbeat(): void {
    this.stopHeartbeat();
    this.heartbeatInterval = setInterval(() => {
      if (this.stompClient?.connected) {
        try {
          this.stompClient.send('/app/ping', {}, JSON.stringify({ timestamp: Date.now() }));
        } catch (_) {
          // ignore
        }
      }
    }, this.config.heartbeatInterval);
  }

  private stopHeartbeat(): void {
    if (this.heartbeatInterval) {
      clearInterval(this.heartbeatInterval);
      this.heartbeatInterval = null;
    }
  }

  static parseGameStateUpdate(message: WebSocketMessage): GameStateUpdateMessage | null {
    if (message.type === 'game_state_update') {
      return message.payload as GameStateUpdateMessage;
    }
    return null;
  }

  static parseGameEvent(message: WebSocketMessage): GameEventMessage | null {
    if (message.type === 'game_event') {
      return message.payload as GameEventMessage;
    }
    return null;
  }

  static parseChatMessage(message: WebSocketMessage): ChatMessageWrapper | null {
    if (message.type === 'chat_message') {
      return message.payload as ChatMessageWrapper;
    }
    return null;
  }

  static parseUnitUpdate(message: WebSocketMessage): UnitUpdateMessage | null {
    if (message.type === 'unit_update') {
      return message.payload as UnitUpdateMessage;
    }
    return null;
  }

  private getOrCreateGameSequenceState(gameId: string): GameSequenceState {
    let state = this.gameSequenceStates.get(gameId);
    if (!state) {
      state = {
        lastProcessedSequence: 0,
        lastProcessedEventSequence: 0,
        messageBuffer: new Map(),
        maxBufferSize: this.DEFAULT_MAX_BUFFER_SIZE,
      };
      this.gameSequenceStates.set(gameId, state);
    }
    return state;
  }

  private extractGameIdFromDestination(destination: string): string | null {
    const match = destination.match(/\/topic\/game\/([^/]+)/);
    return match ? match[1] : null;
  }

  private processSequencedMessage(
    gameId: string,
    message: SequencedMessage,
    callback: MessageHandler,
    parsedMessage: WebSocketMessage
  ): { shouldProcess: boolean; buffered: boolean } {
    const state = this.getOrCreateGameSequenceState(gameId);
    const sequenceNumber = message.sequenceNumber!;
    const expectedSequence = state.lastProcessedSequence + 1;

    if (sequenceNumber === expectedSequence) {
      state.lastProcessedSequence = sequenceNumber;
      if (message.eventSequenceNumber !== undefined) {
        state.lastProcessedEventSequence = message.eventSequenceNumber;
      }

      callback(parsedMessage);
      this.globalMessageHandlers.forEach(handler => handler(parsedMessage));

      this.processBufferedMessages(gameId, state, callback, parsedMessage);
      
      return { shouldProcess: true, buffered: false };
    } else if (sequenceNumber > expectedSequence) {
      if (state.messageBuffer.size >= state.maxBufferSize) {
        console.warn(`Message buffer full for game ${gameId}, forcing resync`);
        return { shouldProcess: false, buffered: false };
      }
      
      state.messageBuffer.set(sequenceNumber, message);
      
      setTimeout(() => {
        if (state.messageBuffer.has(sequenceNumber)) {
          console.warn(`Timeout waiting for message ${expectedSequence} in game ${gameId}, triggering resync`);
          this.triggerStateResync(gameId);
        }
      }, this.OUT_OF_ORDER_TIMEOUT);
      
      return { shouldProcess: false, buffered: true };
    } else {
      console.warn(`Received duplicate or old message for game ${gameId}: expected ${expectedSequence}, got ${sequenceNumber}`);
      return { shouldProcess: false, buffered: false };
    }
  }

  private processBufferedMessages(
    gameId: string,
    state: GameSequenceState,
    callback: MessageHandler,
    originalMessage: WebSocketMessage
  ): void {
    let nextSequence = state.lastProcessedSequence + 1;
    
    while (state.messageBuffer.has(nextSequence)) {
      const bufferedMessage = state.messageBuffer.get(nextSequence)!;
      state.messageBuffer.delete(nextSequence);
      
      state.lastProcessedSequence = nextSequence;
      if (bufferedMessage.eventSequenceNumber !== undefined) {
        state.lastProcessedEventSequence = bufferedMessage.eventSequenceNumber;
      }

      const bufferedParsedMessage = {
        ...originalMessage,
        ...bufferedMessage,
      } as WebSocketMessage;

      callback(bufferedParsedMessage);
      this.globalMessageHandlers.forEach(handler => handler(bufferedParsedMessage));
      
      nextSequence++;
    }
  }

  private triggerStateResync(gameId: string): void {
    console.warn(`Triggering state resync for game ${gameId}`);
    this.sequenceErrorHandlers.forEach(handler => 
      handler(gameId, this.getLastSequenceNumber(gameId), 0)
    );
    this.resetGameSequence(gameId);
  }

  resetGameSequence(gameId: string): void {
    const state = this.gameSequenceStates.get(gameId);
    if (state) {
      state.messageBuffer.clear();
      state.lastProcessedSequence = 0;
      state.lastProcessedEventSequence = 0;
    }
  }

  getLastSequenceNumber(gameId: string): number {
    return this.gameSequenceStates.get(gameId)?.lastProcessedSequence || 0;
  }

  getLastEventSequenceNumber(gameId: string): number {
    return this.gameSequenceStates.get(gameId)?.lastProcessedEventSequence || 0;
  }

  onSequenceError(handler: (gameId: string, expected: number, actual: number) => void): () => void {
    this.sequenceErrorHandlers.add(handler);
    return () => this.sequenceErrorHandlers.delete(handler);
  }

  disconnect(): void {
    this.gameSequenceStates.clear();
    this.sequenceErrorHandlers.clear();
    this.isManualDisconnect = true;
    this.stopHeartbeat();
    
    this.subscriptions.forEach(sub => {
      try {
        this.stompClient?.unsubscribe(sub.id);
      } catch (_) {
        // ignore
      }
    });
    this.subscriptions.clear();

    try {
      this.stompClient?.disconnect(() => {});
    } catch (_) {
      // ignore
    }
    
    this.stompClient = null;
    this.disconnectionHandlers.forEach(handler => handler());
  }
}
