package com.tacticalwargame.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface BulletCommentRepository extends JpaRepository<BulletCommentEntity, Long> {

    List<BulletCommentEntity> findByGameIdOrderByTimestamp(UUID gameId);

    @Query("SELECT b FROM BulletCommentEntity b WHERE b.gameId = :gameId " +
           "AND b.timestamp BETWEEN :startTime AND :endTime ORDER BY b.timestamp")
    List<BulletCommentEntity> findByGameIdAndTimeRange(
            @Param("gameId") UUID gameId,
            @Param("startTime") Long startTime,
            @Param("endTime") Long endTime
    );

    List<BulletCommentEntity> findByGameIdAndTurnNumberOrderByTimestamp(UUID gameId, Integer turnNumber);

    @Query("SELECT b FROM BulletCommentEntity b WHERE b.gameId = :gameId " +
           "AND b.isKeyComment = true ORDER BY b.timestamp")
    List<BulletCommentEntity> findKeyCommentsByGameId(@Param("gameId") UUID gameId);

    List<BulletCommentEntity> findByPlayerIdOrderByCreatedAtDesc(UUID playerId);

    @Query("SELECT b FROM BulletCommentEntity b WHERE b.gameId = :gameId " +
           "AND b.positionX IS NOT NULL AND b.positionY IS NOT NULL " +
           "ORDER BY b.timestamp")
    List<BulletCommentEntity> findPositionCommentsByGameId(@Param("gameId") UUID gameId);
}
