package com.tacticalwargame.interfaces.api;

import com.tacticalwargame.application.service.BulletCommentService;
import com.tacticalwargame.domain.model.BulletComment;
import com.tacticalwargame.interfaces.dto.BulletCommentRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/bullet-comments")
@CrossOrigin(origins = "*")
public class BulletCommentController {

    private final BulletCommentService bulletCommentService;

    @Autowired
    public BulletCommentController(BulletCommentService bulletCommentService) {
        this.bulletCommentService = bulletCommentService;
    }

    @PostMapping
    public ResponseEntity<BulletComment> addComment(@RequestBody BulletCommentRequest request) {
        BulletComment comment = bulletCommentService.addComment(
                UUID.fromString(request.getGameId()),
                UUID.fromString(request.getPlayerId()),
                request.getPlayerName(),
                request.getContent(),
                request.getTimestamp(),
                request.getTurnNumber(),
                request.getPositionX(),
                request.getPositionY(),
                request.getIsSpectator(),
                request.getColor()
        );
        return ResponseEntity.ok(comment);
    }

    @GetMapping("/game/{gameId}")
    public ResponseEntity<List<BulletComment>> getCommentsByGame(@PathVariable String gameId) {
        return ResponseEntity.ok(bulletCommentService.getCommentsByGame(UUID.fromString(gameId)));
    }

    @GetMapping("/game/{gameId}/time-range")
    public ResponseEntity<List<BulletComment>> getCommentsByTimeRange(
            @PathVariable String gameId,
            @RequestParam Long startTime,
            @RequestParam Long endTime) {
        return ResponseEntity.ok(bulletCommentService.getCommentsByGameAndTimeRange(
                UUID.fromString(gameId), startTime, endTime)));
    }

    @GetMapping("/game/{gameId}/turn/{turnNumber}")
    public ResponseEntity<List<BulletComment>> getCommentsByTurn(
            @PathVariable String gameId,
            @PathVariable Integer turnNumber) {
        return ResponseEntity.ok(bulletCommentService.getCommentsByGameAndTurn(
                UUID.fromString(gameId), turnNumber));
    }

    @GetMapping("/game/{gameId}/key")
    public ResponseEntity<List<BulletComment>> getKeyComments(@PathVariable String gameId) {
        return ResponseEntity.ok(bulletCommentService.getKeyCommentsByGame(
                UUID.fromString(gameId)));
    }

    @GetMapping("/game/{gameId}/positions")
    public ResponseEntity<List<BulletComment>> getPositionComments(@PathVariable String gameId) {
        return ResponseEntity.ok(bulletCommentService.getPositionCommentsByGame(
                UUID.fromString(gameId)));
    }

    @PostMapping("/{commentId}/mark-key")
    public ResponseEntity<BulletComment> markAsKeyComment(
            @PathVariable Long commentId,
            @RequestParam Boolean isKeyComment) {
        BulletComment comment = bulletCommentService.markAsKeyComment(commentId, isKeyComment);
        if (comment != null) {
            return ResponseEntity.ok(comment);
        }
        return ResponseEntity.notFound().build();
    }

    @PostMapping("/{commentId}/like")
    public ResponseEntity<BulletComment> likeComment(@PathVariable Long commentId) {
        BulletComment comment = bulletCommentService.likeComment(commentId);
        if (comment != null) {
            return ResponseEntity.ok(comment);
        }
        return ResponseEntity.notFound().build();
    }
}
