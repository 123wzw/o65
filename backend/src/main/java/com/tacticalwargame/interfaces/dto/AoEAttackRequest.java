package com.tacticalwargame.interfaces.dto;

import com.tacticalwargame.domain.model.Position;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AoEAttackRequest {
    private UUID gameId;
    private UUID attackerId;
    private Position centerPosition;
    private int radius;
    private int baseDamage;
    private boolean ignoreCover;
}
