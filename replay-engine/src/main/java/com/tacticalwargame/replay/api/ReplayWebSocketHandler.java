package com.tacticalwargame.replay.api;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tacticalwargame.replay.config.ReplayEngineProperties;
import com.tacticalwargame.replay.core.ReplayEngine;
import com.tacticalwargame.replay.core.ReplaySession;
import com.tacticalwargame.replay.model.PlaybackState;
import com.tacticalwargame.replay.model.ReplayEvent;
import com.tacticalwargame.replay.state.StateRebuilder;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

@Slf4j
@Component
@RequiredArgsConstructor
public class ReplayWebSocketHandler extends TextWebSocketHandler {

    private final ReplayEngine replayEngine;
    private final ReplayEngineProperties properties;
    private final ObjectMapper objectMapper;

    private final Map<String, WebSocketClient> clients = new ConcurrentHashMap<>();

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        String clientId = getClientId(session);
        log.info("WebSocket client connected: {}", clientId);

        WebSocketClient client = new WebSocketClient(session);
        clients.put(clientId, client);

        sendMessage(session, WebSocketMessage.builder()
                .type("CONNECTED")
                .timestamp(LocalDateTime.now())
                .data(Map.of("clientId", clientId, "heartbeatInterval", properties.getWebsocket().getHeartbeatInterval()))
                .build());
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        String clientId = getClientId(session);
        WebSocketClient client = clients.get(clientId);

        if (client == null) {
            log.warn("Received message from unknown client: {}", clientId);
            return;
        }

        try {
            WebSocketCommand command = objectMapper.readValue(message.getPayload(), WebSocketCommand.class);
            handleCommand(client, command);
        } catch (Exception e) {
            log.error("Failed to handle WebSocket command from client: {}", clientId, e);
            sendError(client, "Invalid command: " + e.getMessage());
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) throws Exception {
        String clientId = getClientId(session);
        log.info("WebSocket client disconnected: {}, status: {}", clientId, status);

        WebSocketClient client = clients.remove(clientId);
        if (client != null && client.getReplaySessionId() != null) {
            try {
                ReplaySession replaySession = replayEngine.getSession(client.getReplaySessionId()).orElse(null);
                if (replaySession != null) {
                    replaySession.removeEventListener(client.getEventListener());
                    replaySession.removeStateChangeListener(client.getStateChangeListener());
                    replaySession.removePlaybackStateListener(client.getPlaybackStateListener());
                }
                replayEngine.closeSession(client.getReplaySessionId());
            } catch (Exception e) {
                log.warn("Failed to cleanup replay session for client: {}", clientId, e);
            }
        }
    }

    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) throws Exception {
        String clientId = getClientId(session);
        log.error("WebSocket transport error for client: {}", clientId, exception);
    }

    private void handleCommand(WebSocketClient client, WebSocketCommand command) throws IOException {
        log.debug("Handling command: {} from client: {}", command.getAction(), client.getClientId());

        switch (command.getAction().toUpperCase()) {
            case "CREATE_SESSION":
                handleCreateSession(client, command);
                break;
            case "CLOSE_SESSION":
                handleCloseSession(client);
                break;
            case "PLAY":
                handlePlay(client);
                break;
            case "PAUSE":
                handlePause(client);
                break;
            case "STOP":
                handleStop(client);
                break;
            case "TOGGLE_PAUSE":
                handleTogglePause(client);
                break;
            case "RESTART":
                handleRestart(client);
                break;
            case "SET_SPEED":
                handleSetSpeed(client, command);
                break;
            case "SEEK_TIME":
                handleSeekTime(client, command);
                break;
            case "SEEK_ROUND":
                handleSeekRound(client, command);
                break;
            case "SET_PERSPECTIVE":
                handleSetPerspective(client, command);
                break;
            case "SET_REVERSE":
                handleSetReverse(client, command);
                break;
            case "GET_STATE":
                handleGetState(client);
                break;
            case "GET_METADATA":
                handleGetMetadata(client);
                break;
            case "PING":
                handlePing(client);
                break;
            default:
                sendError(client, "Unknown command: " + command.getAction());
        }
    }

    private void handleCreateSession(WebSocketClient client, WebSocketCommand command) throws IOException {
        String gameId = (String) command.getParameters().get("gameId");
        if (gameId == null) {
            sendError(client, "gameId is required");
            return;
        }

        if (client.getReplaySessionId() != null) {
            replayEngine.closeSession(client.getReplaySessionId());
        }

        ReplaySession session = replayEngine.createSession(gameId);

        Consumer<ReplayEvent> eventListener = event -> {
            try {
                sendMessage(client.getSession(), WebSocketMessage.builder()
                        .type("EVENT")
                        .timestamp(LocalDateTime.now())
                        .sessionId(session.getSessionId())
                        .data(Map.of(
                                "eventId", event.getEventId(),
                                "eventType", event.getEventType(),
                                "relativeTimeMs", event.getRelativeTimeMs(),
                                "roundNumber", event.getRoundNumber(),
                                "payload", event.getPayload()
                        ))
                        .build());
            } catch (IOException e) {
                log.error("Failed to send event to client: {}", client.getClientId(), e);
            }
        };

        Consumer<StateRebuilder.GameState> stateListener = state -> {
            try {
                sendMessage(client.getSession(), WebSocketMessage.builder()
                        .type("STATE_CHANGED")
                        .timestamp(LocalDateTime.now())
                        .sessionId(session.getSessionId())
                        .data(Map.of(
                                "currentRound", state.getCurrentRound(),
                                "currentTimeMs", state.getCurrentTimeMs(),
                                "unitsCount", state.getUnits().size(),
                                "territoriesCount", state.getTerritories().size()
                        ))
                        .build());
            } catch (IOException e) {
                log.error("Failed to send state to client: {}", client.getClientId(), e);
            }
        };

        Consumer<PlaybackState> playbackStateListener = playbackState -> {
            try {
                sendMessage(client.getSession(), WebSocketMessage.builder()
                        .type("PLAYBACK_STATE")
                        .timestamp(LocalDateTime.now())
                        .sessionId(session.getSessionId())
                        .data(Map.of(
                                "isPlaying", playbackState.isPlaying(),
                                "isPaused", playbackState.isPaused(),
                                "currentRelativeTimeMs", playbackState.getCurrentRelativeTimeMs(),
                                "currentRound", playbackState.getCurrentRound(),
                                "playbackSpeed", playbackState.getPlaybackSpeed(),
                                "statusMessage", playbackState.getStatusMessage()
                        ))
                        .build());
            } catch (IOException e) {
                log.error("Failed to send playback state to client: {}", client.getClientId(), e);
            }
        };

        session.addEventListener(eventListener);
        session.addStateChangeListener(stateListener);
        session.addPlaybackStateListener(playbackStateListener);

        client.setReplaySessionId(session.getSessionId());
        client.setEventListener(eventListener);
        client.setStateChangeListener(stateListener);
        client.setPlaybackStateListener(playbackStateListener);

        sendMessage(client.getSession(), WebSocketMessage.builder()
                .type("SESSION_CREATED")
                .timestamp(LocalDateTime.now())
                .sessionId(session.getSessionId())
                .data(Map.of(
                        "sessionId", session.getSessionId(),
                        "gameId", gameId,
                        "totalDurationMs", session.getTotalDurationMs(),
                        "totalRounds", session.getTotalRounds(),
                        "totalEvents", session.getTotalEvents(),
                        "availablePerspectives", session.getAvailablePlayerPerspectives()
                ))
                .build());
    }

    private void handleCloseSession(WebSocketClient client) throws IOException {
        if (client.getReplaySessionId() != null) {
            replayEngine.closeSession(client.getReplaySessionId());
            client.setReplaySessionId(null);
            sendMessage(client.getSession(), WebSocketMessage.builder()
                    .type("SESSION_CLOSED")
                    .timestamp(LocalDateTime.now())
                    .build());
        }
    }

    private void handlePlay(WebSocketClient client) throws IOException {
        if (client.getReplaySessionId() == null) {
            sendError(client, "No active session");
            return;
        }
        replayEngine.play(client.getReplaySessionId());
        sendSuccess(client, "Playback started");
    }

    private void handlePause(WebSocketClient client) throws IOException {
        if (client.getReplaySessionId() == null) {
            sendError(client, "No active session");
            return;
        }
        replayEngine.pause(client.getReplaySessionId());
        sendSuccess(client, "Playback paused");
    }

    private void handleStop(WebSocketClient client) throws IOException {
        if (client.getReplaySessionId() == null) {
            sendError(client, "No active session");
            return;
        }
        replayEngine.stop(client.getReplaySessionId());
        sendSuccess(client, "Playback stopped");
    }

    private void handleTogglePause(WebSocketClient client) throws IOException {
        if (client.getReplaySessionId() == null) {
            sendError(client, "No active session");
            return;
        }
        replayEngine.togglePause(client.getReplaySessionId());
        sendSuccess(client, "Playback toggled");
    }

    private void handleRestart(WebSocketClient client) throws IOException {
        if (client.getReplaySessionId() == null) {
            sendError(client, "No active session");
            return;
        }
        replayEngine.restart(client.getReplaySessionId());
        sendSuccess(client, "Playback restarted");
    }

    private void handleSetSpeed(WebSocketClient client, WebSocketCommand command) throws IOException {
        if (client.getReplaySessionId() == null) {
            sendError(client, "No active session");
            return;
        }
        Number speed = (Number) command.getParameters().get("speed");
        if (speed == null) {
            sendError(client, "speed parameter is required");
            return;
        }
        replayEngine.setSpeed(client.getReplaySessionId(), speed.doubleValue());
        sendSuccess(client, "Speed set to: " + speed.doubleValue());
    }

    private void handleSeekTime(WebSocketClient client, WebSocketCommand command) throws IOException {
        if (client.getReplaySessionId() == null) {
            sendError(client, "No active session");
            return;
        }
        Number timeMs = (Number) command.getParameters().get("timeMs");
        if (timeMs == null) {
            sendError(client, "timeMs parameter is required");
            return;
        }
        replayEngine.seekToTime(client.getReplaySessionId(), timeMs.longValue());
        sendSuccess(client, "Seeked to time: " + timeMs.longValue() + "ms");
    }

    private void handleSeekRound(WebSocketClient client, WebSocketCommand command) throws IOException {
        if (client.getReplaySessionId() == null) {
            sendError(client, "No active session");
            return;
        }
        Number round = (Number) command.getParameters().get("round");
        if (round == null) {
            sendError(client, "round parameter is required");
            return;
        }
        replayEngine.seekToRound(client.getReplaySessionId(), round.intValue());
        sendSuccess(client, "Seeked to round: " + round.intValue());
    }

    private void handleSetPerspective(WebSocketClient client, WebSocketCommand command) throws IOException {
        if (client.getReplaySessionId() == null) {
            sendError(client, "No active session");
            return;
        }
        String playerId = (String) command.getParameters().get("playerId");
        replayEngine.setPlayerPerspective(client.getReplaySessionId(), playerId);
        sendSuccess(client, "Perspective set to: " + playerId);
    }

    private void handleSetReverse(WebSocketClient client, WebSocketCommand command) throws IOException {
        if (client.getReplaySessionId() == null) {
            sendError(client, "No active session");
            return;
        }
        Boolean reverse = (Boolean) command.getParameters().get("reverse");
        if (reverse == null) {
            reverse = false;
        }
        replayEngine.setReversePlayback(client.getReplaySessionId(), reverse);
        sendSuccess(client, "Reverse playback: " + reverse);
    }

    private void handleGetState(WebSocketClient client) throws IOException {
        if (client.getReplaySessionId() == null) {
            sendError(client, "No active session");
            return;
        }

        replayEngine.getSession(client.getReplaySessionId()).ifPresent(session -> {
            try {
                StateRebuilder.GameState state = session.getCurrentState();
                PlaybackState playbackState = session.getPlaybackStateSnapshot();

                sendMessage(client.getSession(), WebSocketMessage.builder()
                        .type("CURRENT_STATE")
                        .timestamp(LocalDateTime.now())
                        .sessionId(session.getSessionId())
                        .data(Map.of(
                                "state", state,
                                "playbackState", playbackState
                        ))
                        .build());
            } catch (IOException e) {
                log.error("Failed to send state to client: {}", client.getClientId(), e);
            }
        });
    }

    private void handleGetMetadata(WebSocketClient client) throws IOException {
        if (client.getReplaySessionId() == null) {
            sendError(client, "No active session");
            return;
        }

        replayEngine.getSession(client.getReplaySessionId()).ifPresent(session -> {
            try {
                sendMessage(client.getSession(), WebSocketMessage.builder()
                        .type("METADATA")
                        .timestamp(LocalDateTime.now())
                        .sessionId(session.getSessionId())
                        .data(Map.of(
                                "metadata", session.getMetadata(),
                                "totalDurationMs", session.getTotalDurationMs(),
                                "totalRounds", session.getTotalRounds(),
                                "totalEvents", session.getTotalEvents()
                        ))
                        .build());
            } catch (IOException e) {
                log.error("Failed to send metadata to client: {}", client.getClientId(), e);
            }
        });
    }

    private void handlePing(WebSocketClient client) throws IOException {
        sendMessage(client.getSession(), WebSocketMessage.builder()
                .type("PONG")
                .timestamp(LocalDateTime.now())
                .build());
    }

    private void sendSuccess(WebSocketClient client, String message) throws IOException {
        sendMessage(client.getSession(), WebSocketMessage.builder()
                .type("SUCCESS")
                .timestamp(LocalDateTime.now())
                .data(Map.of("message", message))
                .build());
    }

    private void sendError(WebSocketClient client, String error) throws IOException {
        sendMessage(client.getSession(), WebSocketMessage.builder()
                .type("ERROR")
                .timestamp(LocalDateTime.now())
                .data(Map.of("error", error))
                .build());
    }

    private void sendMessage(WebSocketSession session, WebSocketMessage message) throws IOException {
        String json = objectMapper.writeValueAsString(message);
        session.sendMessage(new TextMessage(json));
    }

    private String getClientId(WebSocketSession session) {
        return session.getId();
    }

    @lombok.Data
    private static class WebSocketClient {
        private final WebSocketSession session;
        private String clientId;
        private String replaySessionId;
        private Consumer<ReplayEvent> eventListener;
        private Consumer<StateRebuilder.GameState> stateChangeListener;
        private Consumer<PlaybackState> playbackStateListener;

        public WebSocketClient(WebSocketSession session) {
            this.session = session;
            this.clientId = session.getId();
        }
    }

    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class WebSocketMessage {
        private String type;
        private LocalDateTime timestamp;
        private String sessionId;
        private Map<String, Object> data;
    }

    @lombok.Data
    public static class WebSocketCommand {
        private String action;
        private Map<String, Object> parameters;
    }
}
