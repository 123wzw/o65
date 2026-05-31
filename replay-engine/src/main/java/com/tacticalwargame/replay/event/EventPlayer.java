package com.tacticalwargame.replay.event;

import com.tacticalwargame.replay.model.ReplayEvent;
import com.tacticalwargame.replay.model.ReplayEventFilter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

@Slf4j
@Component
@RequiredArgsConstructor
public class EventPlayer {

    private final EventFilter eventFilter;

    public void playEventsForward(List<ReplayEvent> events, int startSequence, int endSequence,
                                  double speed, Consumer<ReplayEvent> eventConsumer,
                                  ReplayEventFilter filter) throws InterruptedException {
        List<ReplayEvent> filteredEvents = getFilteredEvents(events, filter);

        for (int i = startSequence; i <= endSequence && i < filteredEvents.size(); i++) {
            ReplayEvent event = filteredEvents.get(i);

            if (i > startSequence) {
                ReplayEvent prevEvent = filteredEvents.get(i - 1);
                long timeDiff = event.getRelativeTimeMs() - prevEvent.getRelativeTimeMs();
                long sleepTime = (long) (timeDiff / speed);

                if (sleepTime > 0) {
                    Thread.sleep(sleepTime);
                }
            }

            eventConsumer.accept(event);
        }
    }

    public void playEventsBackward(List<ReplayEvent> events, int startSequence, int endSequence,
                                   double speed, Consumer<ReplayEvent> eventConsumer,
                                   ReplayEventFilter filter) throws InterruptedException {
        List<ReplayEvent> filteredEvents = getFilteredEvents(events, filter);

        for (int i = startSequence; i >= endSequence && i >= 0; i--) {
            ReplayEvent event = filteredEvents.get(i);

            if (i < startSequence) {
                ReplayEvent nextEvent = filteredEvents.get(i + 1);
                long timeDiff = nextEvent.getRelativeTimeMs() - event.getRelativeTimeMs();
                long sleepTime = (long) (timeDiff / speed);

                if (sleepTime > 0) {
                    Thread.sleep(sleepTime);
                }
            }

            eventConsumer.accept(event);
        }
    }

    public List<ReplayEvent> getEventsInRange(List<ReplayEvent> events, int fromSequence, int toSequence,
                                              ReplayEventFilter filter) {
        List<ReplayEvent> filteredEvents = getFilteredEvents(events, filter);

        int from = Math.max(0, fromSequence);
        int to = Math.min(filteredEvents.size() - 1, toSequence);

        if (from > to) {
            return Collections.emptyList();
        }

        return new ArrayList<>(filteredEvents.subList(from, to + 1));
    }

    public long calculatePlaybackDuration(List<ReplayEvent> events, double speed) {
        if (events == null || events.size() < 2) {
            return 0;
        }

        long totalTime = events.get(events.size() - 1).getRelativeTimeMs()
                - events.get(0).getRelativeTimeMs();

        return (long) (totalTime / speed);
    }

    public List<ReplayEvent> getFilteredEvents(List<ReplayEvent> events, ReplayEventFilter filter) {
        if (filter == null) {
            return new ArrayList<>(events);
        }
        return eventFilter.filterEvents(events, filter);
    }

    public int findNearestEventSequence(List<ReplayEvent> events, long targetTimeMs) {
        if (events == null || events.isEmpty()) {
            return -1;
        }

        int low = 0;
        int high = events.size() - 1;

        while (low <= high) {
            int mid = (low + high) >>> 1;
            long midTime = events.get(mid).getRelativeTimeMs();

            if (midTime < targetTimeMs) {
                low = mid + 1;
            } else if (midTime > targetTimeMs) {
                high = mid - 1;
            } else {
                return mid;
            }
        }

        if (high < 0) return 0;
        if (low >= events.size()) return events.size() - 1;

        long highDiff = targetTimeMs - events.get(high).getRelativeTimeMs();
        long lowDiff = events.get(low).getRelativeTimeMs() - targetTimeMs;

        return highDiff <= lowDiff ? high : low;
    }

    public int findNearestEventSequenceForRound(List<ReplayEvent> events, int roundNumber) {
        for (int i = 0; i < events.size(); i++) {
            if (events.get(i).getRoundNumber() >= roundNumber) {
                return i;
            }
        }
        return events.size() - 1;
    }
}
