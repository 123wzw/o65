package com.tacticalwargame.infrastructure.persistence;

import javax.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "player_ai_history")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PlayerAiHistoryEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "player_id", nullable = false)
    private UUID playerId;

    @Column(name = "ai_difficulty", nullable = false, length = 20)
    private String aiDifficulty;

    @Column(name = "game_id", nullable = false)
    private UUID gameId;

    @Column(name = "game_mode", length = 50)
    private String gameMode;

    @Column(nullable = false, length = 10)
    private String result;

    @Column(nullable = false)
    private Integer turns;

    @Column(name = "player_units_destroyed")
    private Integer playerUnitsDestroyed;

    @Column(name = "ai_units_destroyed")
    private Integer aiUnitsDestroyed;

    @Column(name = "player_damage_dealt")
    private Integer playerDamageDealt;

    @Column(name = "ai_damage_dealt")
    private Integer aiDamageDealt;

    @Column(name = "aggressiveness_score")
    private Double aggressivenessScore;

    @Column(name = "cooperation_score")
    private Double cooperationScore;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
