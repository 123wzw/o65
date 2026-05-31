package com.tacticalwargame.replay.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
@Entity
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "replay_metadata")
public class ReplayMetadata {

    @Id
    @Column(name = "game_id", nullable = false, length = 64)
    private String gameId;

    @Column(name = "game_name", length = 128)
    private String gameName;

    @Column(name = "game_type", length = 64)
    private String gameType;

    @Column(name = "map_name", length = 64)
    private String mapName;

    @ElementCollection
    @CollectionTable(
        name = "replay_players",
        joinColumns = @JoinColumn(name = "game_id")
    )
    @Column(name = "player_id")
    @Builder.Default
    private List<String> playerIds = new ArrayList<>();

    @ElementCollection
    @CollectionTable(
        name = "replay_player_names",
        joinColumns = @JoinColumn(name = "game_id")
    )
    @Column(name = "player_name")
    @Builder.Default
    private List<String> playerNames = new ArrayList<>();

    @Column(name = "winner", length = 64)
    private String winner;

    @Column(name = "start_time", nullable = false)
    private LocalDateTime startTime;

    @Column(name = "end_time")
    private LocalDateTime endTime;

    @Column(name = "duration_seconds")
    private Long durationSeconds;

    @Column(name = "total_rounds", nullable = false)
    private Integer totalRounds;

    @Column(name = "total_events", nullable = false)
    private Integer totalEvents;

    @Column(name = "event_count_by_type", columnDefinition = "jsonb")
    private String eventCountByType;

    @Column(name = "is_completed", nullable = false)
    @Builder.Default
    private Boolean isCompleted = false;

    @Column(name = "has_snapshots", nullable = false)
    @Builder.Default
    private Boolean hasSnapshots = false;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @Column(name = "file_size_bytes")
    private Long fileSizeBytes;

    @Column(name = "tags", length = 512)
    private String tags;

    @Column(name = "description", length = 1024)
    private String description;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
