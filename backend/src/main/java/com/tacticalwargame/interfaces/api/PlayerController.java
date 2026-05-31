package com.tacticalwargame.interfaces.api;

import com.tacticalwargame.application.game.GameStateService;
import com.tacticalwargame.domain.model.Game;
import com.tacticalwargame.infrastructure.messaging.PlayerSessionManager;
import com.tacticalwargame.interfaces.dto.ApiResponse;
import com.tacticalwargame.interfaces.dto.PlayerResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/players")
public class PlayerController {

    private final GameStateService gameStateService;
    private final PlayerSessionManager playerSessionManager;

    @Autowired
    public PlayerController(GameStateService gameStateService, PlayerSessionManager playerSessionManager) {
        this.gameStateService = gameStateService;
        this.playerSessionManager = playerSessionManager;
    }

    @GetMapping("/{playerId}")
    public ResponseEntity<ApiResponse<PlayerResponse>> getPlayer(@PathVariable UUID playerId) {
        try {
            PlayerResponse response = PlayerResponse.builder()
                    .playerId(playerId)
                    .isOnline(playerSessionManager.isPlayerOnline(playerId))
                    .build();

            return ResponseEntity.ok(ApiResponse.success(response));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Failed to get player: " + e.getMessage()));
        }
    }

    @GetMapping("/{playerId}/games")
    public ResponseEntity<ApiResponse<List<UUID>>> getPlayerGames(@PathVariable UUID playerId) {
        try {
            List<UUID> gameIds = new ArrayList<>(playerSessionManager.getGamesForPlayer(playerId));
            return ResponseEntity.ok(ApiResponse.success(gameIds));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Failed to get player games: " + e.getMessage()));
        }
    }

    @GetMapping("/online")
    public ResponseEntity<ApiResponse<List<PlayerResponse>>> getOnlinePlayers() {
        try {
            List<PlayerResponse> onlinePlayers = playerSessionManager.getAllOnlinePlayers().stream()
                    .map(playerId -> PlayerResponse.builder()
                            .playerId(playerId)
                            .isOnline(true)
                            .build())
                    .collect(Collectors.toList());

            return ResponseEntity.ok(ApiResponse.success(onlinePlayers));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Failed to get online players: " + e.getMessage()));
        }
    }

    @GetMapping("/online/count")
    public ResponseEntity<ApiResponse<Integer>> getOnlinePlayerCount() {
        try {
            int count = playerSessionManager.getOnlinePlayerCount();
            return ResponseEntity.ok(ApiResponse.success(count));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Failed to get online player count: " + e.getMessage()));
        }
    }

    @GetMapping("/game/{gameId}/players")
    public ResponseEntity<ApiResponse<List<PlayerResponse>>> getGamePlayers(@PathVariable UUID gameId) {
        try {
            Game game = gameStateService.getGame(gameId);
            if (game == null) {
                return ResponseEntity.notFound().build();
            }

            List<PlayerResponse> players = game.getPlayers().values().stream()
                    .map(playerInfo -> {
                        int unitCount = game.getUnitsForPlayer(playerInfo.getPlayerId()).size();
                        return PlayerResponse.builder()
                                .playerId(playerInfo.getPlayerId())
                                .playerName(playerInfo.getPlayerName())
                                .team(playerInfo.getTeam())
                                .isReady(playerInfo.isReady())
                                .isOnline(playerSessionManager.isPlayerOnline(playerInfo.getPlayerId()))
                                .unitCount(unitCount)
                                .build();
                    })
                    .collect(Collectors.toList());

            return ResponseEntity.ok(ApiResponse.success(players));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Failed to get game players: " + e.getMessage()));
        }
    }

    @PostMapping("/{playerId}/disconnect")
    public ResponseEntity<ApiResponse<Void>> disconnectPlayer(@PathVariable UUID playerId) {
        try {
            playerSessionManager.disconnectPlayer(playerId);
            return ResponseEntity.ok(ApiResponse.success("Player disconnected successfully", null));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Failed to disconnect player: " + e.getMessage()));
        }
    }
}
