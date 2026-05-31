package com.tacticalwargame.interfaces.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GameResponse {

    private UUID gameId;
    private String gameName;
    private String status;
    private UUID hostPlayerId;
    private int maxPlayers;
    private int currentPlayers;
    private int currentTurn;
    private UUID currentPlayerId;
    private int mapWidth;
    private int mapHeight;
    private Map<UUID, com.tacticalwargame.domain.model.Game.PlayerInfo> players;
    private String weather;
    private long createdAt;
}
