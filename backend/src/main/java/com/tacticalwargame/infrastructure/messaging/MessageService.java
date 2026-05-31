package com.tacticalwargame.infrastructure.messaging;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Service
public class MessageService {

    private final SimpMessagingTemplate messagingTemplate;
    private final PlayerSessionManager playerSessionManager;
    private final Map<UUID, AtomicLong> gameMessageCounters = new ConcurrentHashMap<>();

    @Autowired
    public MessageService(SimpMessagingTemplate messagingTemplate, PlayerSessionManager playerSessionManager) {
        this.messagingTemplate = messagingTemplate;
        this.playerSessionManager = playerSessionManager;
    }

    public void broadcast(String destination, Object payload) {
        messagingTemplate.convertAndSend(destination, payload);
    }

    public void broadcastToGame(UUID gameId, String destination, Object payload) {
        String fullDestination = "/topic/game/" + gameId + destination;
        long messageSequence = getNextMessageSequence(gameId);
        
        if (payload instanceof SequencedMessage) {
            ((SequencedMessage) payload).setSequenceNumber(messageSequence);
        } else {
            SequencedMessageWrapper wrapper = SequencedMessageWrapper.builder()
                    .sequenceNumber(messageSequence)
                    .payload(payload)
                    .timestamp(System.currentTimeMillis())
                    .build();
            messagingTemplate.convertAndSend(fullDestination, wrapper);
            return;
        }
        
        messagingTemplate.convertAndSend(fullDestination, payload);
    }

    public void sendToPlayer(UUID playerId, String destination, Object payload) {
        Set<String> sessions = playerSessionManager.getSessionsForPlayer(playerId);
        for (String sessionId : sessions) {
            String fullDestination = "/queue/" + playerId + destination;
            messagingTemplate.convertAndSend(fullDestination, payload);
        }
    }

    public void sendToSession(String sessionId, String destination, Object payload) {
        messagingTemplate.convertAndSendToUser(sessionId, destination, payload);
    }

    public void sendError(UUID playerId, String message) {
        ErrorMessage errorMessage = ErrorMessage.builder()
                .error(true)
                .message(message)
                .timestamp(System.currentTimeMillis())
                .build();
        sendToPlayer(playerId, "/errors", errorMessage);
    }

    public void sendSuccess(UUID playerId, String message, Object data) {
        SuccessMessage successMessage = SuccessMessage.builder()
                .success(true)
                .message(message)
                .data(data)
                .timestamp(System.currentTimeMillis())
                .build();
        sendToPlayer(playerId, "/success", successMessage);
    }

    public void notifyPlayerJoined(UUID gameId, UUID playerId, Object playerInfo) {
        broadcastToGame(gameId, "/player-joined", PlayerEvent.builder()
                .eventType("PLAYER_JOINED")
                .playerId(playerId)
                .playerInfo(playerInfo)
                .timestamp(System.currentTimeMillis())
                .build());
    }

    public void notifyPlayerLeft(UUID gameId, UUID playerId) {
        broadcastToGame(gameId, "/player-left", PlayerEvent.builder()
                .eventType("PLAYER_LEFT")
                .playerId(playerId)
                .timestamp(System.currentTimeMillis())
                .build());
    }

    public void notifyGameStarted(UUID gameId) {
        broadcastToGame(gameId, "/game-started", GameEvent.builder()
                .eventType("GAME_STARTED")
                .gameId(gameId)
                .timestamp(System.currentTimeMillis())
                .build());
    }

    public void notifyTurnChanged(UUID gameId, int turnNumber, UUID currentPlayerId) {
        broadcastToGame(gameId, "/turn-changed", TurnEvent.builder()
                .eventType("TURN_CHANGED")
                .gameId(gameId)
                .turnNumber(turnNumber)
                .currentPlayerId(currentPlayerId)
                .timestamp(System.currentTimeMillis())
                .build());
    }

    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class ErrorMessage {
        private boolean error;
        private String message;
        private long timestamp;
    }

    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class SuccessMessage {
        private boolean success;
        private String message;
        private Object data;
        private long timestamp;
    }

    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class TurnEvent implements SequencedMessage {
        private String eventType;
        private UUID gameId;
        private int turnNumber;
        private UUID currentPlayerId;
        private long timestamp;
        private Long sequenceNumber;
    }

    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class PlayerEvent implements SequencedMessage {
        private String eventType;
        private UUID playerId;
        private Object playerInfo;
        private long timestamp;
        private Long sequenceNumber;
    }

    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class GameEvent implements SequencedMessage {
        private String eventType;
        private UUID gameId;
        private long timestamp;
        private Long sequenceNumber;
    }

    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class UnitEvent implements SequencedMessage {
        private String eventType;
        private UUID gameId;
        private UUID unitId;
        private Object unitState;
        private long timestamp;
        private Long sequenceNumber;
        private Long eventSequenceNumber;
    }

    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class SequencedMessageWrapper {
        private Long sequenceNumber;
        private Object payload;
        private long timestamp;
    }

    public interface SequencedMessage {
        Long getSequenceNumber();
        void setSequenceNumber(Long sequenceNumber);
    }

    private long getNextMessageSequence(UUID gameId) {
        return gameMessageCounters.computeIfAbsent(gameId, k -> new AtomicLong(0))
                .incrementAndGet();
    }

    public void notifyUnitMoved(UUID gameId, UUID unitId, Object unitState, Long eventSequenceNumber) {
        broadcastToGame(gameId, "/unit-moved", UnitEvent.builder()
                .eventType("UNIT_MOVED")
                .gameId(gameId)
                .unitId(unitId)
                .unitState(unitState)
                .eventSequenceNumber(eventSequenceNumber)
                .timestamp(System.currentTimeMillis())
                .build());
    }

    public void notifyUnitAttacked(UUID gameId, UUID attackerId, UUID targetId, Object combatResult, Long eventSequenceNumber) {
        broadcastToGame(gameId, "/unit-attacked", UnitEvent.builder()
                .eventType("UNIT_ATTACKED")
                .gameId(gameId)
                .unitId(attackerId)
                .unitState(combatResult)
                .eventSequenceNumber(eventSequenceNumber)
                .timestamp(System.currentTimeMillis())
                .build());
    }

    public void notifyUnitDamaged(UUID gameId, UUID unitId, Object damageResult, Long eventSequenceNumber) {
        broadcastToGame(gameId, "/unit-damaged", UnitEvent.builder()
                .eventType("UNIT_DAMAGED")
                .gameId(gameId)
                .unitId(unitId)
                .unitState(damageResult)
                .eventSequenceNumber(eventSequenceNumber)
                .timestamp(System.currentTimeMillis())
                .build());
    }

    public void notifyUnitDestroyed(UUID gameId, UUID unitId, Long eventSequenceNumber) {
        broadcastToGame(gameId, "/unit-destroyed", UnitEvent.builder()
                .eventType("UNIT_DESTROYED")
                .gameId(gameId)
                .unitId(unitId)
                .eventSequenceNumber(eventSequenceNumber)
                .timestamp(System.currentTimeMillis())
                .build());
    }

    public void resetGameSequence(UUID gameId) {
        gameMessageCounters.put(gameId, new AtomicLong(0));
    }
}
