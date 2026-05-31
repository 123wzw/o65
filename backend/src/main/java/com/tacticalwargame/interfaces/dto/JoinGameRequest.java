package com.tacticalwargame.interfaces.dto;

import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class JoinGameRequest {

    @NotNull(message = "Player ID is required")
    private java.util.UUID playerId;

    @NotBlank(message = "Player name is required")
    private String playerName;

    @Min(value = 1, message = "Team number must be at least 1")
    private int team;
}
