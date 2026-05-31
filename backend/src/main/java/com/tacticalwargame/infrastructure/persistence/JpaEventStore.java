package com.tacticalwargame.infrastructure.persistence;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tacticalwargame.domain.event.DomainEvent;
import com.tacticalwargame.domain.event.EventStore;
import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Repository
public class JpaEventStore implements EventStore {

    private static final Logger log = LoggerFactory.getLogger(JpaEventStore.class);
    private static final int MAX_RETRY_ATTEMPTS = 5;

    private final JpaEventStoreRepository jpaEventStoreRepository;
    private final GameSequenceRepository gameSequenceRepository;
    private final ObjectMapper objectMapper;

    @PersistenceContext
    private EntityManager entityManager;

    private final Map<UUID, Object> gameLocks = new ConcurrentHashMap<>();

    @Autowired
    public JpaEventStore(JpaEventStoreRepository jpaEventStoreRepository,
                         GameSequenceRepository gameSequenceRepository,
                         ObjectMapper objectMapper) {
        this.jpaEventStoreRepository = jpaEventStoreRepository;
        this.gameSequenceRepository = gameSequenceRepository;
        this.objectMapper = objectMapper;
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    @Retryable(
            value = {OptimisticLockingFailureException.class, RuntimeException.class},
            maxAttempts = MAX_RETRY_ATTEMPTS,
            backoff = @Backoff(delay = 50, multiplier = 2)
    )
    public void saveEvents(UUID aggregateId, List<DomainEvent> events, Long expectedVersion) {
        if (events.isEmpty()) {
            return;
        }

        UUID gameId = events.get(0).getGameId();
        Object gameLock = gameLocks.computeIfAbsent(gameId, k -> new Object());

        synchronized (gameLock) {
            try {
                Long currentVersion = jpaEventStoreRepository.findMaxVersionByAggregateId(aggregateId);
                if (currentVersion == null) {
                    currentVersion = 0L;
                }

                if (!currentVersion.equals(expectedVersion)) {
                    throw new RuntimeException(
                            String.format("Concurrency conflict for aggregate %s: expected version %d but found %d",
                                    aggregateId, expectedVersion, currentVersion));
                }

                GameSequenceEntity sequenceEntity = gameSequenceRepository
                        .findByGameIdWithLock(gameId)
                        .orElseGet(() -> {
                            GameSequenceEntity newSequence = GameSequenceEntity.create(gameId);
                            return gameSequenceRepository.saveAndFlush(newSequence);
                        });

                Long gameSequence = sequenceEntity.getNextSequenceNumber();
                Long nextSequence = gameSequence + events.size();

                LocalDateTime now = LocalDateTime.now();
                List<EventEntity> entities = new ArrayList<>();
                long eventSequence = gameSequence;

                for (DomainEvent event : events) {
                    currentVersion++;
                    eventSequence++;

                    if (event.getOccurredAt() == null) {
                        event.setOccurredAt(now);
                    }
                    event.setSequenceNumber(eventSequence);

                    EventEntity entity = EventEntity.builder()
                            .eventId(event.getEventId())
                            .aggregateId(event.getAggregateId())
                            .gameId(event.getGameId())
                            .version(currentVersion)
                            .eventType(event.getEventType())
                            .payload(serializePayload(event))
                            .occurredAt(event.getOccurredAt())
                            .sequenceNumber(eventSequence)
                            .build();

                    entities.add(entity);
                }

                sequenceEntity.setNextSequenceNumber(nextSequence);
                gameSequenceRepository.saveAndFlush(sequenceEntity);

                jpaEventStoreRepository.saveAllAndFlush(entities);

                entityManager.flush();
                entityManager.clear();

                log.debug("Saved {} events for game {}, sequence range: {} - {}",
                        events.size(), gameId, gameSequence + 1, eventSequence);

            } catch (OptimisticLockingFailureException e) {
                log.warn("Optimistic lock conflict for game {}, retrying... (attempts left: {})",
                        gameId, MAX_RETRY_ATTEMPTS - 1);
                throw e;
            } catch (Exception e) {
                log.error("Failed to save {} events for game {}: {}",
                        events.size(), gameId, e.getMessage(), e);
                throw e;
            }
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<DomainEvent> getEventsForAggregate(UUID aggregateId) {
        List<EventEntity> entities = jpaEventStoreRepository.findByAggregateIdOrderByVersionAsc(aggregateId);
        return deserializeEvents(entities);
    }

    @Override
    @Transactional(readOnly = true)
    public List<DomainEvent> getEventsForAggregate(UUID aggregateId, Long fromVersion) {
        List<EventEntity> entities = jpaEventStoreRepository
                .findByAggregateIdAndVersionGreaterThanOrderByVersionAsc(aggregateId, fromVersion);
        return deserializeEvents(entities);
    }

    @Override
    @Transactional(readOnly = true)
    public List<DomainEvent> getEventsForGame(UUID gameId) {
        List<EventEntity> entities = jpaEventStoreRepository.findByGameIdOrderBySequenceNumberAsc(gameId);
        return deserializeEvents(entities);
    }

    @Override
    @Transactional(readOnly = true)
    public List<DomainEvent> getEventsForGame(UUID gameId, Long fromSequence) {
        List<EventEntity> entities = jpaEventStoreRepository
                .findByGameIdAndSequenceNumberGreaterThanOrderBySequenceNumberAsc(gameId, fromSequence);
        return deserializeEvents(entities);
    }

    @Override
    @Transactional(readOnly = true)
    public Long getNextSequenceNumber(UUID aggregateId) {
        Long maxVersion = jpaEventStoreRepository.findMaxVersionByAggregateId(aggregateId);
        return maxVersion == null ? 1L : maxVersion + 1;
    }

    @Override
    @Transactional(readOnly = true)
    public boolean exists(UUID aggregateId) {
        return jpaEventStoreRepository.existsByAggregateId(aggregateId);
    }

    private String serializePayload(DomainEvent event) {
        try {
            return objectMapper.writeValueAsString(event);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to serialize event payload", e);
        }
    }

    @SuppressWarnings("unchecked")
    private DomainEvent deserializePayload(EventEntity entity) {
        try {
            Class<? extends DomainEvent> eventClass = (Class<? extends DomainEvent>)
                    Class.forName("com.tacticalwargame.domain.event." + entity.getEventType());
            return objectMapper.readValue(entity.getPayload(), eventClass);
        } catch (ClassNotFoundException e) {
            throw new RuntimeException("Event class not found: " + entity.getEventType(), e);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to deserialize event payload", e);
        }
    }

    private List<DomainEvent> deserializeEvents(List<EventEntity> entities) {
        List<DomainEvent> events = new ArrayList<>();
        for (EventEntity entity : entities) {
            events.add(deserializePayload(entity));
        }
        return events;
    }
}
