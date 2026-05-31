package com.tacticalwargame.replay.event;

import com.tacticalwargame.replay.model.ReplayEvent;
import com.tacticalwargame.replay.model.ReplayEventFilter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Component
@RequiredArgsConstructor
public class EventFilter {

    public List<ReplayEvent> filterEvents(List<ReplayEvent> events, ReplayEventFilter filter) {
        if (filter == null) {
            return new ArrayList<>(events);
        }

        return events.stream()
                .filter(filter::matches)
                .collect(Collectors.toList());
    }

    public List<ReplayEvent> filterByEventType(List<ReplayEvent> events, String eventType) {
        return events.stream()
                .filter(e -> eventType.equals(e.getEventType()))
                .collect(Collectors.toList());
    }

    public List<ReplayEvent> filterByPlayerId(List<ReplayEvent> events, String playerId) {
        return events.stream()
                .filter(e -> playerId.equals(e.getPlayerId()))
                .collect(Collectors.toList());
    }

    public List<ReplayEvent> filterByRoundRange(List<ReplayEvent> events, int fromRound, int toRound) {
        return events.stream()
                .filter(e -> e.getRoundNumber() >= fromRound && e.getRoundNumber() <= toRound)
                .collect(Collectors.toList());
    }

    public List<ReplayEvent> filterByTimeRange(List<ReplayEvent> events, long fromTimeMs, long toTimeMs) {
        return events.stream()
                .filter(e -> e.getRelativeTimeMs() >= fromTimeMs && e.getRelativeTimeMs() <= toTimeMs)
                .collect(Collectors.toList());
    }

    public List<ReplayEvent> filterKeyEvents(List<ReplayEvent> events) {
        return events.stream()
                .filter(ReplayEvent::getIsKeyEvent)
                .collect(Collectors.toList());
    }

    public List<ReplayEvent> excludeEventTypes(List<ReplayEvent> events, List<String> excludedTypes) {
        if (excludedTypes == null || excludedTypes.isEmpty()) {
            return new ArrayList<>(events);
        }

        return events.stream()
                .filter(e -> !excludedTypes.contains(e.getEventType()))
                .collect(Collectors.toList());
    }

    public List<ReplayEvent> includeOnlyEventTypes(List<ReplayEvent> events, List<String> includedTypes) {
        if (includedTypes == null || includedTypes.isEmpty()) {
            return new ArrayList<>(events);
        }

        return events.stream()
                .filter(e -> includedTypes.contains(e.getEventType()))
                .collect(Collectors.toList());
    }
}
