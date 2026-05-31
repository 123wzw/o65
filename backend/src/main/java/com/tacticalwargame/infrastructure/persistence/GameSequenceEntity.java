package com.tacticalwargame.infrastructure.persistence;

import javax.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Entity
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "game_sequences")
public class GameSequenceEntity {

    @Id
    @Column(name = "game_id", nullable = false)
    private UUID gameId;

    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    @Column(name = "next_sequence_number", nullable = false)
    private Long nextSequenceNumber;

    public static GameSequenceEntity create(UUID gameId) {
        return GameSequenceEntity.builder()
                .gameId(gameId)
                .nextSequenceNumber(1L)
                .build();
    }

    public Long getAndIncrement() {
        return nextSequenceNumber++;
    }

    public void advanceBy(int count) {
        nextSequenceNumber += count;
    }
}
