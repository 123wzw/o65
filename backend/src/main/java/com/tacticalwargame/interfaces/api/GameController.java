package com.tacticalwargame.interfaces.api;

import com.tacticalwargame.application.game.GameStateService;
import com.tacticalwargame.application.game.SynchronizationService;
import com.tacticalwargame.domain.model.Game;
import com.tacticalwargame.interfaces.dto.*;
import javax.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/games")
public class GameController {

    private final GameStateService gameStateService;
    private final SynchronizationService synchronizationService;

    @Autowired
    public GameController(GameStateService gameStateService, SynchronizationService synchronizationService) {
        this.gameStateService = gameStateService;
        this.synchronizationService = synchronizationService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<GameResponse>> createGame(@Valid @RequestBody CreateGameRequest request) {
        try {
            Game game = gameStateService.createGame(
                    request.getGameName(),
                    request.getHostPlayerId(),
                    request.getHostPlayerName(),
                    request.getMaxPlayers(),
                    request.getMapWidth(),
                    request.getMapHeight()
            );

            GameResponse response = toGameResponse(game);
            synchronizationService.broadcastGameCreated(game);

            return ResponseEntity.ok(ApiResponse.success("Game created successfully", response));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Failed to create game: " + e.getMessage()));
        }
    }

    @PostMapping("/{gameId}/join")
    public ResponseEntity<ApiResponse<GameResponse>> joinGame(
            @PathVariable UUID gameId,
            @Valid @RequestBody JoinGameRequest request) {
        try {
            Game game = gameStateService.joinGame(
                    gameId,
                    request.getPlayerId(),
                    request.getPlayerName(),
                    request.getTeam()
            );

            GameResponse response = toGameResponse(game);
            synchronizationService.broadcastPlayerJoined(game, request.getPlayerId());

            return ResponseEntity.ok(ApiResponse.success("Joined game successfully", response));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Failed to join game: " + e.getMessage()));
        }
    }

    @PostMapping("/{gameId}/start")
    public ResponseEntity<ApiResponse<GameResponse>> startGame(@PathVariable UUID gameId) {
        try {
            Game game = gameStateService.startGame(gameId);

            GameResponse response = toGameResponse(game);
            synchronizationService.broadcastGameStarted(game);

            return ResponseEntity.ok(ApiResponse.success("Game started successfully", response));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Failed to start game: " + e.getMessage()));
        }
    }

    @GetMapping("/{gameId}")
    public ResponseEntity<ApiResponse<GameResponse>> getGame(@PathVariable UUID gameId) {
        try {
            Game game = gameStateService.getGame(gameId);
            if (game == null) {
                return ResponseEntity.notFound().build();
            }

            GameResponse response = toGameResponse(game);
            return ResponseEntity.ok(ApiResponse.success(response));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Failed to get game: " + e.getMessage()));
        }
    }

    @GetMapping("/{gameId}/events")
    public ResponseEntity<ApiResponse<List<com.tacticalwargame.domain.event.DomainEvent>>> getGameEvents(
            @PathVariable UUID gameId,
            @RequestParam(required = false) Long fromSequence) {
        try {
            List<com.tacticalwargame.domain.event.DomainEvent> events;
            if (fromSequence != null) {
                events = gameStateService.getGameEvents(gameId, fromSequence);
            } else {
                events = gameStateService.getGameEvents(gameId);
            }

            return ResponseEntity.ok(ApiResponse.success(events));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Failed to get game events: " + e.getMessage()));
        }
    }

    @PostMapping("/{gameId}/snapshot")
    public ResponseEntity<ApiResponse<Void>> createSnapshot(@PathVariable UUID gameId) {
        try {
            Game game = gameStateService.getGame(gameId);
            if (game == null) {
                return ResponseEntity.notFound().build();
            }

            gameStateService.createSnapshot(game);
            return ResponseEntity.ok(ApiResponse.success("Snapshot created successfully", null));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Failed to create snapshot: " + e.getMessage()));
        }
    }

    private GameResponse toGameResponse(Game game) {
        return GameResponse.builder()
                .gameId(game.getId())
                .gameName(game.getGameName())
                .status(game.getStatus().name())
                .hostPlayerId(game.getHostPlayerId())
                .maxPlayers(game.getMaxPlayers())
                .currentPlayers(game.getPlayers().size())
                .currentTurn(game.getCurrentTurn())
                .currentPlayerId(game.getCurrentPlayerId())
                .mapWidth(game.getMapWidth())
                .mapHeight(game.getMapHeight())
                .players(game.getPlayers())
                .weather(game.getCurrentWeather() != null ? game.getCurrentWeather().getType().name() : null)
                .createdAt(System.currentTimeMillis())
                .build();
    }
}
