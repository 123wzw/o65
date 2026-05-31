package com.tacticalwargame.ai.communication;

import com.tacticalwargame.ai.config.AIBotProperties;
import com.tacticalwargame.ai.model.GameState;
import com.tacticalwargame.ai.service.BotScheduler;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.WebSocketMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.io.IOException;
import java.util.concurrent.atomic.AtomicReference;

@Slf4j
@Component
@RequiredArgsConstructor
public class GameEventListener extends TextWebSocketHandler {

    private final AIBotProperties properties;
    private final MessageConverter messageConverter;
    private final BotScheduler botScheduler;

    private final AtomicReference<WebSocketSession> currentSession = new AtomicReference<>();
    private volatile boolean connected = false;
    private int reconnectAttempts = 0;

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        log.info("WebSocket connection established");
        currentSession.set(session);
        connected = true;
        reconnectAttempts = 0;
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        String payload = message.getPayload();
        log.debug("Received message: {}", payload);

        try {
            GameEvent event = messageConverter.parseMessage(payload);
            handleGameEvent(event);
        } catch (Exception e) {
            log.error("Error handling message: {}", payload, e);
        }
    }

    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) throws Exception {
        log.error("WebSocket transport error", exception);
        connected = false;
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) throws Exception {
        log.info("WebSocket connection closed: {}", status);
        connected = false;
        currentSession.set(null);

        attemptReconnect();
    }

    private void handleGameEvent(GameEvent event) {
        switch (event.getType()) {
            case GAME_STATE_UPDATED:
                handleGameStateUpdated(event);
                break;
            case TURN_STARTED:
                handleTurnStarted(event);
                break;
            case ACTION_EXECUTED:
                handleActionExecuted(event);
                break;
            case GAME_ENDED:
                handleGameEnded(event);
                break;
            case ERROR:
                handleError(event);
                break;
            default:
                log.debug("Unhandled event type: {}", event.getType());
        }
    }

    private void handleGameStateUpdated(GameEvent event) {
        if (event.getGameState() != null) {
            GameState gameState = event.getGameState();
            log.debug("Game state updated for game: {}, turn: {}", 
                    gameState.getGameId(), gameState.getTurnNumber());
        }
    }

    private void handleTurnStarted(GameEvent event) {
        if (event.getGameState() != null && event.getPlayerId() != null) {
            GameState gameState = event.getGameState();
            log.info("Turn started for player: {} in game: {}", 
                    event.getPlayerId(), gameState.getGameId());
            
            botScheduler.scheduleAllBotsForGame(gameState.getGameId(), gameState);
        }
    }

    private void handleActionExecuted(GameEvent event) {
        log.debug("Action executed: {} in game: {}", event.getAction(), event.getGameId());
    }

    private void handleGameEnded(GameEvent event) {
        log.info("Game ended: {}", event.getGameId());
    }

    private void handleError(GameEvent event) {
        log.error("Game error: {} - {}", event.getGameId(), event.getMessage());
    }

    public void sendMessage(String message) {
        WebSocketSession session = currentSession.get();
        if (session != null && session.isOpen()) {
            try {
                session.sendMessage(new TextMessage(message));
                log.debug("Sent message: {}", message);
            } catch (IOException e) {
                log.error("Failed to send message", e);
                throw new RuntimeException("Failed to send WebSocket message", e);
            }
        } else {
            log.warn("WebSocket session is not available, cannot send message");
            throw new IllegalStateException("WebSocket session is not connected");
        }
    }

    private void attemptReconnect() {
        if (reconnectAttempts >= properties.getWebsocket().getReconnectAttempts()) {
            log.error("Max reconnect attempts reached, giving up");
            return;
        }

        reconnectAttempts++;
        long delay = properties.getWebsocket().getReconnectDelayMs() * reconnectAttempts;
        
        log.info("Attempting reconnection in {}ms (attempt {}/{})", 
                delay, reconnectAttempts, properties.getWebsocket().getReconnectAttempts());

        try {
            Thread.sleep(delay);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return;
        }
    }

    public boolean isConnected() {
        return connected;
    }

    public void disconnect() {
        WebSocketSession session = currentSession.get();
        if (session != null && session.isOpen()) {
            try {
                session.close();
            } catch (IOException e) {
                log.error("Error closing WebSocket session", e);
            }
        }
    }

    public static class GameEvent {
        private EventType type;
        private String gameId;
        private String playerId;
        private GameState gameState;
        private Object action;
        private String message;

        public enum EventType {
            GAME_STATE_UPDATED,
            TURN_STARTED,
            ACTION_EXECUTED,
            GAME_ENDED,
            ERROR,
            PING,
            PONG
        }

        public EventType getType() { return type; }
        public void setType(EventType type) { this.type = type; }
        public String getGameId() { return gameId; }
        public void setGameId(String gameId) { this.gameId = gameId; }
        public String getPlayerId() { return playerId; }
        public void setPlayerId(String playerId) { this.playerId = playerId; }
        public GameState getGameState() { return gameState; }
        public void setGameState(GameState gameState) { this.gameState = gameState; }
        public Object getAction() { return action; }
        public void setAction(Object action) { this.action = action; }
        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }
    }
}
