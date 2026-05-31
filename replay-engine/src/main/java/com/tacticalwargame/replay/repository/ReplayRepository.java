package com.tacticalwargame.replay.repository;

import com.tacticalwargame.replay.model.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface ReplayRepository extends JpaRepository<ReplayMetadata, String> {

    Optional<ReplayMetadata> findMetadataByGameId(String gameId);

    boolean existsByGameId(String gameId);

    @Query("SELECT e FROM ReplayEvent e WHERE e.gameId = :gameId ORDER BY e.eventSequence")
    List<ReplayEvent> findEventsByGameId(@Param("gameId") String gameId);

    @Query("SELECT e FROM ReplayEvent e WHERE e.gameId = :gameId ORDER BY e.eventSequence")
    List<ReplayEvent> findEventsByGameIdPaged(@Param("gameId") String gameId, Pageable pageable);

    default List<ReplayEvent> findEventsByGameIdPaged(String gameId, int page, int size) {
        return findEventsByGameIdPaged(gameId, org.springframework.data.domain.PageRequest.of(page, size));
    }

    @Query("SELECT e FROM ReplayEvent e WHERE e.gameId = :gameId AND e.eventSequence BETWEEN :from AND :to ORDER BY e.eventSequence")
    List<ReplayEvent> findEventsByGameIdAndSequenceRange(
            @Param("gameId") String gameId,
            @Param("from") int fromSequence,
            @Param("to") int toSequence);

    @Query("SELECT e FROM ReplayEvent e WHERE e.gameId = :gameId AND e.roundNumber = :round ORDER BY e.eventSequence")
    List<ReplayEvent> findEventsByGameIdAndRound(
            @Param("gameId") String gameId,
            @Param("round") int roundNumber);

    @Query("SELECT e FROM ReplayEvent e WHERE e.gameId = :gameId AND e.eventType = :eventType ORDER BY e.eventSequence")
    List<ReplayEvent> findEventsByGameIdAndEventType(
            @Param("gameId") String gameId,
            @Param("eventType") String eventType);

    @Query("SELECT e FROM ReplayEvent e WHERE e.gameId = :gameId AND e.playerId = :playerId ORDER BY e.eventSequence")
    List<ReplayEvent> findEventsByGameIdAndPlayerId(
            @Param("gameId") String gameId,
            @Param("playerId") String playerId);

    @Query("SELECT e FROM ReplayEvent e WHERE e.gameId = :gameId AND e.isKeyEvent = true ORDER BY e.eventSequence")
    List<ReplayEvent> findKeyEventsByGameId(@Param("gameId") String gameId);

    @Query("SELECT i FROM ReplayIndex i WHERE i.gameId = :gameId ORDER BY i.eventSequence")
    List<ReplayIndex> findIndicesByGameId(@Param("gameId") String gameId);

    @Query("SELECT i FROM ReplayIndex i WHERE i.gameId = :gameId AND i.isKeyEvent = true ORDER BY i.eventSequence")
    List<ReplayIndex> findKeyIndicesByGameId(@Param("gameId") String gameId);

    @Query("SELECT s FROM ReplayStateSnapshot s WHERE s.gameId = :gameId ORDER BY s.eventSequence")
    List<ReplayStateSnapshot> findSnapshotsByGameId(@Param("gameId") String gameId);

    @Query("SELECT s FROM ReplayStateSnapshot s WHERE s.gameId = :gameId AND s.eventSequence <= :sequence ORDER BY s.eventSequence DESC")
    List<ReplayStateSnapshot> findSnapshotsByGameIdBeforeSequence(
            @Param("gameId") String gameId,
            @Param("sequence") int eventSequence,
            Pageable pageable);

    default Optional<ReplayStateSnapshot> findNearestSnapshotBefore(String gameId, int eventSequence) {
        List<ReplayStateSnapshot> results = findSnapshotsByGameIdBeforeSequence(
                gameId, eventSequence, org.springframework.data.domain.PageRequest.of(0, 1));
        return results.isEmpty() ? Optional.empty() : Optional.of(results.get(0));
    }

    @Query("SELECT s FROM ReplayStateSnapshot s WHERE s.gameId = :gameId AND s.roundNumber = :round ORDER BY s.eventSequence")
    List<ReplayStateSnapshot> findSnapshotsByGameIdAndRound(
            @Param("gameId") String gameId,
            @Param("round") int roundNumber);

    @Query("SELECT m FROM ReplayMetadata m WHERE " +
           "(:gameName IS NULL OR m.gameName LIKE %:gameName%) AND " +
           "(:gameType IS NULL OR m.gameType = :gameType) AND " +
           "(:mapName IS NULL OR m.mapName LIKE %:mapName%) AND " +
           "(:winner IS NULL OR m.winner = :winner) AND " +
           "(:isCompleted IS NULL OR m.isCompleted = :isCompleted) AND " +
           "(:fromTime IS NULL OR m.startTime >= :fromTime) AND " +
           "(:toTime IS NULL OR m.startTime <= :toTime)")
    Page<ReplayMetadata> searchReplays(
            @Param("gameName") String gameName,
            @Param("gameType") String gameType,
            @Param("mapName") String mapName,
            @Param("winner") String winner,
            @Param("isCompleted") Boolean isCompleted,
            @Param("fromTime") LocalDateTime fromTime,
            @Param("toTime") LocalDateTime toTime,
            Pageable pageable);

    @Query("SELECT COUNT(e) FROM ReplayEvent e WHERE e.gameId = :gameId")
    Long countEventsByGameId(@Param("gameId") String gameId);

    @Query("SELECT e.eventType, COUNT(e) FROM ReplayEvent e WHERE e.gameId = :gameId GROUP BY e.eventType")
    List<Object[]> countEventsByTypeForGame(@Param("gameId") String gameId);

    @Query("SELECT MAX(e.roundNumber) FROM ReplayEvent e WHERE e.gameId = :gameId")
    Integer findMaxRoundForGame(@Param("gameId") String gameId);

    @Query("SELECT MAX(e.relativeTimeMs) FROM ReplayEvent e WHERE e.gameId = :gameId")
    Long findMaxRelativeTimeForGame(@Param("gameId") String gameId);

    <S extends ReplayStateSnapshot> S saveSnapshot(S entity);

    <S extends ReplayEvent> S saveEvent(S entity);

    <S extends ReplayIndex> S saveIndex(S entity);

    void deleteByGameId(String gameId);

    @Query("SELECT m FROM ReplayMetadata m JOIN m.playerIds p WHERE p = :playerId")
    List<ReplayMetadata> findReplaysByPlayerId(@Param("playerId") String playerId);

    @Query("SELECT m FROM ReplayMetadata m WHERE m.durationSeconds >= :minDuration AND m.durationSeconds <= :maxDuration")
    List<ReplayMetadata> findReplaysByDurationRange(
            @Param("minDuration") Integer minDuration,
            @Param("maxDuration") Integer maxDuration);

    @Query("SELECT m FROM ReplayMetadata m WHERE m.totalRounds >= :minRounds AND m.totalRounds <= :maxRounds")
    List<ReplayMetadata> findReplaysByRoundRange(
            @Param("minRounds") Integer minRounds,
            @Param("maxRounds") Integer maxRounds);
}
