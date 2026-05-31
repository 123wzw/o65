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
@Table(name = "replay_index", indexes = {
    @Index(name = "idx_replay_index_game_id", columnList = "game_id"),
    @Index(name = "idx_replay_index_game_round", columnList = "game_id, round_number"),
    @Index(name = "idx_replay_index_game_timestamp", columnList = "game_id, event_timestamp"),
    @Index(name = "idx_replay_index_game_type", columnList = "game_id, event_type")
})
public class ReplayIndex {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "game_id", nullable = false, length = 64)
    private String gameId;

    @Column(name = "event_id", nullable = false, length = 64)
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

    @Column(name = "is_key_event", nullable = false)
    @Builder.Default
    private Boolean isKeyEvent = false;

    @Column(name = "key_event_description", length = 256)
    private String keyEventDescription;

    @Column(name = "payload_offset")
    private Long payloadOffset;

    @Column(name = "payload_size")
    private Integer payloadSize;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
