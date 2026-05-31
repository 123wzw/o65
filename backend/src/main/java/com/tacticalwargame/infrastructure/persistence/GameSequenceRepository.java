package com.tacticalwargame.infrastructure.persistence;

import javax.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface GameSequenceRepository extends JpaRepository<GameSequenceEntity, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT g FROM GameSequenceEntity g WHERE g.gameId = :gameId")
    Optional<GameSequenceEntity> findByGameIdWithLock(@Param("gameId") UUID gameId);

    @Query("SELECT g.nextSequenceNumber FROM GameSequenceEntity g WHERE g.gameId = :gameId")
    Optional<Long> findNextSequenceNumberByGameId(@Param("gameId") UUID gameId);
}
