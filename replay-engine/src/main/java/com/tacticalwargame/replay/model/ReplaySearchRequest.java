package com.tacticalwargame.replay.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReplaySearchRequest {

    private String gameId;

    private String gameName;

    private String gameType;

    private String mapName;

    private List<String> playerIds;

    private String winner;

    private LocalDateTime startTimeFrom;

    private LocalDateTime startTimeTo;

    private Integer minDurationSeconds;

    private Integer maxDurationSeconds;

    private Integer minRounds;

    private Integer maxRounds;

    private Boolean isCompleted;

    private String tags;

    private Integer page = 0;

    private Integer size = 20;

    private String sortBy = "startTime";

    private String sortDirection = "DESC";
}
