package com.tacticalwargame.infrastructure.snapshot;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.redis.core.RedisHash;
import org.springframework.data.redis.core.TimeToLive;

import java.time.LocalDateTime;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@RedisHash("snapshot")
public class SnapshotEntity {

    @Id
    private String id;

    private UUID aggregateId;

    private Long version;

    private String aggregateType;

    private String payload;

    private LocalDateTime createdAt;

    @TimeToLive(unit = TimeUnit.DAYS)
    private Long ttl;
}
