package com.tacticalwargame.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface PlayerAiHistoryRepository extends JpaRepository<PlayerAiHistoryEntity, Long> {

    List<PlayerAiHistoryEntity> findByPlayerIdOrderByCreatedAtDesc(UUID playerId);

    List<PlayerAiHistoryEntity> findByPlayerIdAndAiDifficultyOrderByCreatedAtDesc(UUID playerId, String aiDifficulty);

    @Query("SELECT COUNT(p) FROM PlayerAiHistoryEntity p WHERE p.playerId = :playerId " +
           "AND p.aiDifficulty = :difficulty AND p.result = 'WIN'")
    Long countWinsByPlayerAndDifficulty(@Param("playerId") UUID playerId,
                                        @Param("difficulty") String difficulty);

    @Query("SELECT COUNT(p) FROM PlayerAiHistoryEntity p WHERE p.playerId = :playerId " +
           "AND p.aiDifficulty = :difficulty")
    Long countGamesByPlayerAndDifficulty(@Param("playerId") UUID playerId,
                                         @Param("difficulty") String difficulty);

    @Query("SELECT AVG(p.aggressivenessScore) FROM PlayerAiHistoryEntity p " +
           "WHERE p.playerId = :playerId AND p.aiDifficulty = :difficulty")
    Double getAverageAggressivenessByPlayerAndDifficulty(@Param("playerId") UUID playerId,
                                                          @Param("difficulty") String difficulty);

    @Query("SELECT AVG(p.cooperationScore) FROM PlayerAiHistoryEntity p " +
           "WHERE p.playerId = :playerId AND p.aiDifficulty = :difficulty")
    Double getAverageCooperationByPlayerAndDifficulty(@Param("playerId") UUID playerId,
                                                        @Param("difficulty") String difficulty);
}
