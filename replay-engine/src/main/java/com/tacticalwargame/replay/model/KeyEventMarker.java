package com.tacticalwargame.replay.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class KeyEventMarker {

    private String eventId;

    private String eventType;

    private String description;

    private LocalDateTime eventTimestamp;

    private Long relativeTimeMs;

    private Integer roundNumber;

    private String playerId;

    private String playerName;

    private Map<String, Object> eventData;

    private String thumbnailUrl;

    private KeyEventCategory category;

    private int importance;

    public enum KeyEventCategory {
        COMBAT,
        STRATEGIC,
        ECONOMIC,
        DIPLOMATIC,
        VICTORY,
        OTHER
    }
}
