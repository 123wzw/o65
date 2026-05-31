package com.tacticalwargame.interfaces.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PlayerResponse {

    private UUID playerId;
    private String playerName;
    private int team;
    private boolean isReady;
    private boolean isOnline;
    private int unitCount;
}
