package com.tacticalwargame.infrastructure.persistence;

import javax.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "ai_difficulty_config")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AiDifficultyConfigEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "difficulty_level", nullable = false, unique = true, length = 20)
    private String difficultyLevel;

    @Column(name = "aggressiveness_base", nullable = false)
    private Double aggressivenessBase;

    @Column(name = "cooperation_base", nullable = false)
    private Double cooperationBase;

    @Column(name = "decision_speed_ms", nullable = false)
    private Integer decisionSpeedMs;

    @Column(name = "vision_bonus", nullable = false)
    private Integer visionBonus;

    @Column(name = "damage_bonus", nullable = false)
    private Double damageBonus;

    @Column(name = "defense_bonus", nullable = false)
    private Double defenseBonus;

    @Column(name = "allow_flanking")
    private Boolean allowFlanking;

    @Column(name = "allow_encirclement")
    private Boolean allowEncirclement;

    @Column(name = "allow_focus_fire")
    private Boolean allowFocusFire;

    @Column(name = "allow_retreat")
    private Boolean allowRetreat;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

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
