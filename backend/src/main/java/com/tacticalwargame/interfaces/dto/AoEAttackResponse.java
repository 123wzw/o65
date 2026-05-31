package com.tacticalwargame.interfaces.dto;

import com.tacticalwargame.application.combat.CombatEngine;
import com.tacticalwargame.domain.model.Position;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AoEAttackResponse {
    private boolean success;
    private UUID attackerId;
    private Position centerPosition;
    private int radius;
    private List<CombatEngine.AoEDamageResult> damageResults;
    private Long eventSequenceNumber;
    private String reason;
}
