package com.tacticalwargame.interfaces.dto;

import javax.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AttackUnitRequest {

    @NotNull(message = "Attacker unit ID is required")
    private UUID attackerId;

    @NotNull(message = "Target unit ID is required")
    private UUID targetId;
}
