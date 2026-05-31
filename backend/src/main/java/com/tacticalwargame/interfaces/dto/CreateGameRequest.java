package com.tacticalwargame.interfaces.dto;

import javax.validation.constraints.Max;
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
public class CreateGameRequest {

    @NotBlank(message = "Game name is required")
    private String gameName;

    @NotNull(message = "Host player ID is required")
    private java.util.UUID hostPlayerId;

    @NotBlank(message = "Host player name is required")
    private String hostPlayerName;

    @Min(value = 2, message = "Minimum 2 players required")
    @Max(value = 8, message = "Maximum 8 players allowed")
    private int maxPlayers;

    @Min(value = 10, message = "Minimum map width is 10")
    @Max(value = 100, message = "Maximum map width is 100")
    private int mapWidth;

    @Min(value = 10, message = "Minimum map height is 10")
    @Max(value = 100, message = "Maximum map height is 100")
    private int mapHeight;
}
