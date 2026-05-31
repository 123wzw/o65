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
public class PlayerJoinedEvent extends DomainEvent {

    private UUID playerId;
    private String playerName;
    private int team;

    public PlayerJoinedEvent(UUID aggregateId, Long version, UUID gameId,
                             UUID playerId, String playerName, int team) {
        super(aggregateId, version, gameId);
        this.playerId = playerId;
        this.playerName = playerName;
        this.team = team;
    }
}
