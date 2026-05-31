package com.tacticalwargame.replay.repository;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tacticalwargame.replay.model.ReplayMetadata;
import com.tacticalwargame.replay.model.ReplaySearchRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class ReplayMetadataService {

    private final ReplayRepository replayRepository;
    private final ObjectMapper objectMapper;

    public Optional<ReplayMetadata> getMetadata(String gameId) {
        return replayRepository.findMetadataByGameId(gameId);
    }

    public boolean exists(String gameId) {
        return replayRepository.existsByGameId(gameId);
    }

    @Transactional
    public ReplayMetadata createMetadata(ReplayMetadata metadata) {
        log.info("Creating replay metadata for game: {}", metadata.getGameId());
        return replayRepository.save(metadata);
    }

    @Transactional
    public ReplayMetadata updateMetadata(ReplayMetadata metadata) {
        log.info("Updating replay metadata for game: {}", metadata.getGameId());
        return replayRepository.save(metadata);
    }

    @Transactional
    public void deleteMetadata(String gameId) {
        log.info("Deleting replay metadata for game: {}", gameId);
        replayRepository.deleteByGameId(gameId);
    }

    public Page<ReplayMetadata> searchReplays(ReplaySearchRequest request) {
        Sort sort = Sort.by(
                "DESC".equalsIgnoreCase(request.getSortDirection())
                        ? Sort.Direction.DESC
                        : Sort.Direction.ASC,
                request.getSortBy()
        );

        PageRequest pageRequest = PageRequest.of(
                request.getPage(),
                request.getSize(),
                sort
        );

        return replayRepository.searchReplays(
                request.getGameName(),
                request.getGameType(),
                request.getMapName(),
                request.getWinner(),
                request.getIsCompleted(),
                request.getStartTimeFrom(),
                request.getStartTimeTo(),
                pageRequest
        );
    }

    public List<ReplayMetadata> getReplaysByPlayer(String playerId) {
        return replayRepository.findReplaysByPlayerId(playerId);
    }

    public List<ReplayMetadata> getReplaysByDurationRange(Integer minDuration, Integer maxDuration) {
        return replayRepository.findReplaysByDurationRange(minDuration, maxDuration);
    }

    public List<ReplayMetadata> getReplaysByRoundRange(Integer minRounds, Integer maxRounds) {
        return replayRepository.findReplaysByRoundRange(minRounds, maxRounds);
    }

    public Map<String, Long> getEventCountByType(String gameId) {
        List<Object[]> results = replayRepository.countEventsByTypeForGame(gameId);
        Map<String, Long> counts = new HashMap<>();

        for (Object[] result : results) {
            String eventType = (String) result[0];
            Long count = (Long) result[1];
            counts.put(eventType, count);
        }

        return counts;
    }

    public Long getTotalEventCount(String gameId) {
        return replayRepository.countEventsByGameId(gameId);
    }

    public Integer getTotalRounds(String gameId) {
        return replayRepository.findMaxRoundForGame(gameId);
    }

    public Long getTotalDuration(String gameId) {
        return replayRepository.findMaxRelativeTimeForGame(gameId);
    }

    @Transactional
    public void updateEventCounts(String gameId) {
        ReplayMetadata metadata = replayRepository.findMetadataByGameId(gameId).orElse(null);
        if (metadata == null) {
            return;
        }

        Long totalEvents = getTotalEventCount(gameId);
        Integer totalRounds = getTotalRounds(gameId);
        Long durationMs = getTotalDuration(gameId);
        Map<String, Long> eventCounts = getEventCountByType(gameId);

        metadata.setTotalEvents(totalEvents != null ? totalEvents.intValue() : 0);
        metadata.setTotalRounds(totalRounds != null ? totalRounds : 0);
        metadata.setDurationSeconds(durationMs != null ? durationMs / 1000 : 0);

        try {
            metadata.setEventCountByType(objectMapper.writeValueAsString(eventCounts));
        } catch (JsonProcessingException e) {
            log.warn("Failed to serialize event counts for game: {}", gameId, e);
        }

        replayRepository.save(metadata);
    }

    @Transactional
    public void markAsCompleted(String gameId) {
        ReplayMetadata metadata = replayRepository.findMetadataByGameId(gameId).orElse(null);
        if (metadata != null) {
            metadata.setIsCompleted(true);
            metadata.setEndTime(java.time.LocalDateTime.now());
            replayRepository.save(metadata);
        }
    }

    @Transactional
    public void markHasSnapshots(String gameId, boolean hasSnapshots) {
        ReplayMetadata metadata = replayRepository.findMetadataByGameId(gameId).orElse(null);
        if (metadata != null) {
            metadata.setHasSnapshots(hasSnapshots);
            replayRepository.save(metadata);
        }
    }
}
