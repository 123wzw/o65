package com.tacticalwargame.application.service;

import com.tacticalwargame.domain.model.BulletComment;
import com.tacticalwargame.infrastructure.messaging.MessageService;
import com.tacticalwargame.infrastructure.persistence.BulletCommentEntity;
import com.tacticalwargame.infrastructure.persistence.BulletCommentRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class BulletCommentService {

    private final BulletCommentRepository bulletCommentRepository;
    private final MessageService messageService;

    @Autowired
    public BulletCommentService(BulletCommentRepository bulletCommentRepository,
                                 MessageService messageService) {
        this.bulletCommentRepository = bulletCommentRepository;
        this.messageService = messageService;
    }

    @Transactional
    public BulletComment addComment(UUID gameId, UUID playerId, String playerName,
                                    String content, Long timestamp, Integer turnNumber,
                                    Integer positionX, Integer positionY,
                                    Boolean isSpectator, String color) {
        BulletCommentEntity entity = BulletCommentEntity.builder()
                .gameId(gameId)
                .playerId(playerId)
                .playerName(playerName)
                .content(content)
                .timestamp(timestamp)
                .turnNumber(turnNumber)
                .positionX(positionX)
                .positionY(positionY)
                .isSpectator(isSpectator != null ? isSpectator : true)
                .color(color != null ? color : "#ffffff")
                .isKeyComment(false)
                .likes(0)
                .build();

        entity = bulletCommentRepository.save(entity);

        BulletComment comment = toDomain(entity);
        messageService.broadcastToGame(gameId, "/bullet-comment", comment);

        return comment;
    }

    @Transactional(readOnly = true)
    public List<BulletComment> getCommentsByGame(UUID gameId) {
        return bulletCommentRepository.findByGameIdOrderByTimestamp(gameId)
                .stream()
                .map(this::toDomain)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<BulletComment> getCommentsByGameAndTimeRange(UUID gameId, Long startTime, Long endTime) {
        return bulletCommentRepository.findByGameIdAndTimeRange(gameId, startTime, endTime)
                .stream()
                .map(this::toDomain)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<BulletComment> getCommentsByGameAndTurn(UUID gameId, Integer turnNumber) {
        return bulletCommentRepository.findByGameIdAndTurnNumberOrderByTimestamp(gameId, turnNumber)
                .stream()
                .map(this::toDomain)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<BulletComment> getKeyCommentsByGame(UUID gameId) {
        return bulletCommentRepository.findKeyCommentsByGameId(gameId)
                .stream()
                .map(this::toDomain)
                .collect(Collectors.toList());
    }

    @Transactional
    public BulletComment markAsKeyComment(Long commentId, Boolean isKeyComment) {
        return bulletCommentRepository.findById(commentId)
                .map(entity -> {
                    entity.setIsKeyComment(isKeyComment);
                    return toDomain(bulletCommentRepository.save(entity));
                })
                .orElse(null);
    }

    @Transactional
    public BulletComment likeComment(Long commentId) {
        return bulletCommentRepository.findById(commentId)
                .map(entity -> {
                    entity.setLikes(entity.getLikes() + 1);
                    return toDomain(bulletCommentRepository.save(entity));
                })
                .orElse(null);
    }

    @Transactional(readOnly = true)
    public List<BulletComment> getPositionCommentsByGame(UUID gameId) {
        return bulletCommentRepository.findPositionCommentsByGameId(gameId)
                .stream()
                .map(this::toDomain)
                .collect(Collectors.toList());
    }

    private BulletComment toDomain(BulletCommentEntity entity) {
        return BulletComment.builder()
                .id(entity.getId())
                .gameId(entity.getGameId())
                .playerId(entity.getPlayerId())
                .playerName(entity.getPlayerName())
                .content(entity.getContent())
                .timestamp(entity.getTimestamp())
                .turnNumber(entity.getTurnNumber())
                .positionX(entity.getPositionX())
                .positionY(entity.getPositionY())
                .isSpectator(entity.getIsSpectator())
                .isKeyComment(entity.getIsKeyComment())
                .likes(entity.getLikes())
                .color(entity.getColor())
                .build();
    }
}
