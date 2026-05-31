package com.tacticalwargame.infrastructure.snapshot;

import com.tacticalwargame.domain.aggregate.AbstractAggregateRoot;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class SnapshotStrategy {

    private final RedisSnapshotService snapshotService;

    @Value("${game.snapshot.event-threshold:50}")
    private int eventThreshold;

    @Value("${game.snapshot.time-interval-minutes:10}")
    private int timeIntervalMinutes;

    private final Map<UUID, Long> eventCountSinceLastSnapshot = new ConcurrentHashMap<>();
    private final Map<UUID, LocalDateTime> lastSnapshotTime = new ConcurrentHashMap<>();

    public SnapshotStrategy(RedisSnapshotService snapshotService) {
        this.snapshotService = snapshotService;
    }

    public boolean shouldCreateSnapshot(UUID aggregateId, long eventsSinceLastSnapshot) {
        return eventsSinceLastSnapshot >= eventThreshold;
    }

    public boolean shouldCreateSnapshotByTime(UUID aggregateId) {
        LocalDateTime lastTime = lastSnapshotTime.get(aggregateId);
        if (lastTime == null) {
            return true;
        }
        return java.time.Duration.between(lastTime, LocalDateTime.now()).toMinutes() >= timeIntervalMinutes;
    }

    public <T extends AbstractAggregateRoot> void recordEvent(UUID aggregateId, T aggregate) {
        eventCountSinceLastSnapshot.merge(aggregateId, 1L, Long::sum);

        Long count = eventCountSinceLastSnapshot.get(aggregateId);
        if (shouldCreateSnapshot(aggregateId, count)) {
            createSnapshot(aggregateId, aggregate);
        }
    }

    public <T extends AbstractAggregateRoot> void createSnapshot(UUID aggregateId, T aggregate) {
        snapshotService.saveSnapshot(aggregateId, aggregate, aggregate.getVersion());
        eventCountSinceLastSnapshot.put(aggregateId, 0L);
        lastSnapshotTime.put(aggregateId, LocalDateTime.now());
    }

    @Scheduled(fixedDelayString = "${game.snapshot.time-interval-minutes:10}")
    public void createTimeBasedSnapshots() {
        lastSnapshotTime.forEach((aggregateId, lastTime) -> {
            if (shouldCreateSnapshotByTime(aggregateId)) {
                eventCountSinceLastSnapshot.put(aggregateId, 0L);
                lastSnapshotTime.put(aggregateId, LocalDateTime.now());
            }
        });
    }

    public void resetCounters(UUID aggregateId) {
        eventCountSinceLastSnapshot.put(aggregateId, 0L);
        lastSnapshotTime.put(aggregateId, LocalDateTime.now());
    }

    public long getEventsSinceLastSnapshot(UUID aggregateId) {
        return eventCountSinceLastSnapshot.getOrDefault(aggregateId, 0L);
    }

    public LocalDateTime getLastSnapshotTime(UUID aggregateId) {
        return lastSnapshotTime.get(aggregateId);
    }

    public int getEventThreshold() {
        return eventThreshold;
    }

    public int getTimeIntervalMinutes() {
        return timeIntervalMinutes;
    }
}
