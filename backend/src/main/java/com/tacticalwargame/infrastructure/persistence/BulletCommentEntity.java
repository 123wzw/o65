package com.tacticalwargame.infrastructure.persistence;

import javax.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "bullet_comments")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BulletCommentEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "game_id", nullable = false)
    private UUID gameId;

    @Column(name = "player_id", nullable = false)
    private UUID playerId;

    @Column(name = "player_name", nullable = false, length = 100)
    private String playerName;

    @Column(nullable = false, length = 500)
    private String content;

    @Column(nullable = false)
    private Long timestamp;

    @Column(name = "turn_number", nullable = false)
    private Integer turnNumber;

    @Column(name = "position_x")
    private Integer positionX;

    @Column(name = "position_y")
    private Integer positionY;

    @Column(name = "is_spectator")
    private Boolean isSpectator;

    @Column(name = "is_key_comment")
    private Boolean isKeyComment;

    @Column(nullable = false)
    private Integer likes;

    @Column(length = 20)
    private String color;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        if (likes == null) likes = 0;
        if (isSpectator == null) isSpectator = true;
        if (isKeyComment == null) isKeyComment = false;
        if (color == null) color = "#ffffff";
    }
}
