package com.tacticalwargame.domain.event;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

import java.util.UUID;

@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
public class GameCreatedEvent extends DomainEvent {

    private String gameName;
    private UUID hostPlayerId;
    private int maxPlayers;
    private int mapWidth;
    private int mapHeight;

    public GameCreatedEvent(UUID aggregateId, Long version, UUID gameId,
                            String gameName, UUID hostPlayerId, int maxPlayers,
                            int mapWidth, int mapHeight) {
        super(aggregateId, version, gameId);
        this.gameName = gameName;
        this.hostPlayerId = hostPlayerId;
        this.maxPlayers = maxPlayers;
        this.mapWidth = mapWidth;
        this.mapHeight = mapHeight;
    }
}
