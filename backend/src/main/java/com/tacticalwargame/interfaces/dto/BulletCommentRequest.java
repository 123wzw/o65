package com.tacticalwargame.interfaces.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BulletCommentRequest {
    private String gameId;
    private String playerId;
    private String playerName;
    private String content;
    private Long timestamp;
    private Integer turnNumber;
    private Integer positionX;
    private Integer positionY;
    private Boolean isSpectator;
    private String color;
}
