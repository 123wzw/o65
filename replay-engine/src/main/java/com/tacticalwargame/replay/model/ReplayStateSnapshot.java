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
@Table(name = "replay_state_snapshot", indexes = {
    @Index(name = "idx_snapshot_game_id", columnList = "game_id"),
    @Index(name = "idx_snapshot_game_round", columnList = "game_id, round_number"),
    @Index(name = "idx_snapshot_game_timestamp", columnList = "game_id, snapshot_timestamp")
})
public class ReplayStateSnapshot {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "game_id", nullable = false, length = 64)
    private String gameId;

    @Column(name = "snapshot_timestamp", nullable = false)
    private LocalDateTime snapshotTimestamp;

    @Column(name = "relative_time_ms", nullable = false)
    private Long relativeTimeMs;

    @Column(name = "round_number", nullable = false)
    private Integer roundNumber;

    @Column(name = "event_sequence", nullable = false)
    private Integer eventSequence;

    @Column(name = "snapshot_type", length = 32)
    @Builder.Default
    private String snapshotType = "FULL";

    @Column(name = "serialized_state", nullable = false, columnDefinition = "text")
    private String serializedState;

    @Column(name = "state_format", length = 32)
    @Builder.Default
    private String stateFormat = "JSON";

    @Column(name = "state_version", length = 16)
    @Builder.Default
    private String stateVersion = "1.0";

    @Column(name = "compression_algorithm", length = 32)
    private String compressionAlgorithm;

    @Column(name = "uncompressed_size_bytes")
    private Long uncompressedSizeBytes;

    @Column(name = "compressed_size_bytes")
    private Long compressedSizeBytes;

    @Column(name = "checksum", length = 64)
    private String checksum;

    @Column(name = "hash_algorithm", length = 32)
    private String hashAlgorithm;

    @Column(name = "is_valid", nullable = false)
    @Builder.Default
    private Boolean isValid = true;

    @Column(name = "validation_error", length = 512)
    private String validationError;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
