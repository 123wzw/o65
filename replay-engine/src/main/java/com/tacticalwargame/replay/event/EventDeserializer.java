package com.tacticalwargame.replay.event;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tacticalwargame.replay.model.ReplayEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Component
@RequiredArgsConstructor
public class EventDeserializer {

    private final ObjectMapper objectMapper;
    private final Map<String, Class<?>> eventTypeCache = new ConcurrentHashMap<>();

    public <T> T deserializePayload(ReplayEvent event, Class<T> targetType) {
        if (event.getPayload() == null || event.getPayload().isEmpty()) {
            return null;
        }

        try {
            return objectMapper.readValue(event.getPayload(), targetType);
        } catch (JsonProcessingException e) {
            log.error("Failed to deserialize event payload for event: {}, type: {}",
                    event.getEventId(), event.getEventType(), e);
            throw new EventDeserializationException(
                    "Failed to deserialize payload for event: " + event.getEventId(), e);
        }
    }

    public Map<String, Object> deserializeToMap(ReplayEvent event) {
        if (event.getPayload() == null || event.getPayload().isEmpty()) {
            return new HashMap<>();
        }

        try {
            return objectMapper.readValue(event.getPayload(), Map.class);
        } catch (JsonProcessingException e) {
            log.error("Failed to deserialize event payload to map for event: {}",
                    event.getEventId(), e);
            return new HashMap<>();
        }
    }

    public Object deserializeByPayloadClass(ReplayEvent event) {
        if (event.getPayloadClass() == null || event.getPayload() == null) {
            return deserializeToMap(event);
        }

        try {
            Class<?> payloadClass = getPayloadClass(event.getPayloadClass());
            return deserializePayload(event, payloadClass);
        } catch (ClassNotFoundException e) {
            log.warn("Payload class not found: {}, falling back to Map", event.getPayloadClass());
            return deserializeToMap(event);
        }
    }

    private Class<?> getPayloadClass(String className) throws ClassNotFoundException {
        Class<?> cachedClass = eventTypeCache.get(className);
        if (cachedClass != null) {
            return cachedClass;
        }

        Class<?> clazz = Class.forName(className);
        eventTypeCache.put(className, clazz);
        return clazz;
    }

    public Map<String, Object> deserializeMetadata(ReplayEvent event) {
        if (event.getMetadata() == null || event.getMetadata().isEmpty()) {
            return new HashMap<>();
        }

        try {
            return objectMapper.readValue(event.getMetadata(), Map.class);
        } catch (JsonProcessingException e) {
            log.warn("Failed to deserialize event metadata: {}", event.getEventId(), e);
            return new HashMap<>();
        }
    }

    public static class EventDeserializationException extends RuntimeException {
        public EventDeserializationException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
