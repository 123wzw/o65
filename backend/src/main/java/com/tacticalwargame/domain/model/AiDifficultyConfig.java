package com.tacticalwargame.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AiDifficultyConfig {
    private Long id;
    private String difficultyLevel;
    private Double aggressivenessBase;
    private Double cooperationBase;
    private Integer decisionSpeedMs;
    private Integer visionBonus;
    private Double damageBonus;
    private Double defenseBonus;
    private Boolean allowFlanking;
    private Boolean allowEncirclement;
    private Boolean allowFocusFire;
    private Boolean allowRetreat;
}
