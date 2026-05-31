package com.tacticalwargame.ai.communication;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.tacticalwargame.ai.model.Action;
import com.tacticalwargame.ai.model.GameState;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

@Slf4j
@Component
public class MessageConverter {

    private final ObjectMapper objectMapper;

    public MessageConverter() {
        this.objectMapper = new ObjectMapper();
        this.objectMapper.registerModule(new JavaTimeModule());
    }

    public GameEventListener.GameEvent parseMessage(String message) {
        try {
            return objectMapper.readValue(message, GameEventListener.GameEvent.class);
        } catch (JsonProcessingException e) {
            log.error("Failed to parse message: {}", message, e);
            throw new RuntimeException("Failed to parse WebSocket message", e);
        }
    }

    public String convertActionToMessage(String gameId, String playerId, Action action) {
        Map<String, Object> message = new HashMap<>();
        message.put("type", "ACTION");
        message.put("gameId", gameId);
        message.put("playerId", playerId);
        message.put("action", convertActionToMap(action));

        try {
            return objectMapper.writeValueAsString(message);
        } catch (JsonProcessingException e) {
            log.error("Failed to convert action to JSON", e);
            throw new RuntimeException("Failed to serialize action", e);
        }
    }

    public String convertEndTurnToMessage(String gameId, String playerId) {
        Map<String, Object> message = new HashMap<>();
        message.put("type", "END_TURN");
        message.put("gameId", gameId);
        message.put("playerId", playerId);

        try {
            return objectMapper.writeValueAsString(message);
        } catch (JsonProcessingException e) {
            log.error("Failed to convert end turn to JSON", e);
            throw new RuntimeException("Failed to serialize end turn", e);
        }
    }

    public String convertGameStateUpdate(GameState gameState) {
        Map<String, Object> message = new HashMap<>();
        message.put("type", "GAME_STATE");
        message.put("gameState", gameState);

        try {
            return objectMapper.writeValueAsString(message);
        } catch (JsonProcessingException e) {
            log.error("Failed to convert game state to JSON", e);
            throw new RuntimeException("Failed to serialize game state", e);
        }
    }

    private Map<String, Object> convertActionToMap(Action action) {
        Map<String, Object> actionMap = new HashMap<>();
        actionMap.put("type", action.getType().name());
        actionMap.put("unitId", action.getUnitId());

        if (action.getTargetPosition() != null) {
            Map<String, Integer> position = new HashMap<>();
            position.put("x", action.getTargetPosition().getX());
            position.put("y", action.getTargetPosition().getY());
            actionMap.put("targetPosition", position);
        }

        if (action.getTargetUnitId() != null) {
            actionMap.put("targetUnitId", action.getTargetUnitId());
        }

        return actionMap;
    }

    public <T> T convertFromJson(String json, Class<T> clazz) {
        try {
            return objectMapper.readValue(json, clazz);
        } catch (JsonProcessingException e) {
            log.error("Failed to convert JSON to {}: {}", clazz.getSimpleName(), json, e);
            throw new RuntimeException("Failed to deserialize JSON", e);
        }
    }

    public String convertToJson(Object object) {
        try {
            return objectMapper.writeValueAsString(object);
        } catch (JsonProcessingException e) {
            log.error("Failed to convert object to JSON", e);
            throw new RuntimeException("Failed to serialize object", e);
        }
    }
}
