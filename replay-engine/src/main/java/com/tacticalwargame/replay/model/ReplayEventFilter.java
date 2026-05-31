package com.tacticalwargame.replay.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Set;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReplayEventFilter {

    private Set<String> includeEventTypes;

    private Set<String> excludeEventTypes;

    private Set<String> playerIds;

    private Integer fromRound;

    private Integer toRound;

    private Long fromRelativeTimeMs;

    private Long toRelativeTimeMs;

    private boolean keyEventsOnly;

    private boolean includeReversedEvents;

    public boolean matches(ReplayEvent event) {
        if (keyEventsOnly && !event.getIsKeyEvent()) {
            return false;
        }

        if (includeEventTypes != null && !includeEventTypes.isEmpty()) {
            if (!includeEventTypes.contains(event.getEventType())) {
                return false;
            }
        }

        if (excludeEventTypes != null && !excludeEventTypes.isEmpty()) {
            if (excludeEventTypes.contains(event.getEventType())) {
                return false;
            }
        }

        if (playerIds != null && !playerIds.isEmpty()) {
            if (event.getPlayerId() == null || !playerIds.contains(event.getPlayerId())) {
                return false;
            }
        }

        if (fromRound != null && event.getRoundNumber() < fromRound) {
            return false;
        }

        if (toRound != null && event.getRoundNumber() > toRound) {
            return false;
        }

        if (fromRelativeTimeMs != null && event.getRelativeTimeMs() < fromRelativeTimeMs) {
            return false;
        }

        if (toRelativeTimeMs != null && event.getRelativeTimeMs() > toRelativeTimeMs) {
            return false;
        }

        return true;
    }
}
