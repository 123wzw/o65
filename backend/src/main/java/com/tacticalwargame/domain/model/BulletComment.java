package com.tacticalwargame.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BulletComment {
    private Long id;
    private UUID gameId;
    private UUID playerId;
    private String playerName;
    private String content;
    private Long timestamp;
    private Integer turnNumber;
    private Integer positionX;
    private Integer positionY;
    private Boolean isSpectator;
    private Boolean isKeyComment;
    private Integer likes;
    private String color;
}
