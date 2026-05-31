package com.tacticalwargame.replay.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Entity
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "replay_event", indexes = {
    @Index(name = "idx_event_game_id", columnList = "game_id"),
    @Index(name = "idx_event_game_sequence", columnList = "game_id, event_sequence")
})
public class ReplayEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "game_id", nullable = false, length = 64)
    private String gameId;

    @Column(name = "event_id", nullable = false, length = 64, unique = true)
    private String eventId;

    @Column(name = "event_type", nullable = false, length = 64)
    private String eventType;

    @Column(name = "event_timestamp", nullable = false)
    private LocalDateTime eventTimestamp;

    @Column(name = "relative_time_ms", nullable = false)
    private Long relativeTimeMs;

    @Column(name = "round_number", nullable = false)
    private Integer roundNumber;

    @Column(name = "player_id", length = 64)
    private String playerId;

    @Column(name = "event_sequence", nullable = false)
    private Integer eventSequence;

    @Column(name = "payload", columnDefinition = "jsonb")
    private String payload;

    @Column(name = "payload_class", length = 256)
    private String payloadClass;

    @Column(name = "aggregate_id", length = 64)
    private String aggregateId;

    @Column(name = "aggregate_type", length = 64)
    private String aggregateType;

    @Column(name = "version")
    private Long version;

    @Column(name = "metadata", columnDefinition = "jsonb")
    private String metadata;

    @Column(name = "is_key_event", nullable = false)
    @Builder.Default
    private Boolean isKeyEvent = false;

    @Column(name = "key_event_description", length = 256)
    private String keyEventDescription;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
