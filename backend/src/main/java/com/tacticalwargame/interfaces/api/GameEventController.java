package com.tacticalwargame.interfaces.api;

import com.tacticalwargame.application.combat.CombatEngine;
import com.tacticalwargame.application.game.ActionQueue;
import com.tacticalwargame.application.game.GameStateService;
import com.tacticalwargame.application.game.SynchronizationService;
import com.tacticalwargame.application.game.TurnManager;
import com.tacticalwargame.domain.model.Game;
import com.tacticalwargame.domain.model.Position;
import com.tacticalwargame.infrastructure.messaging.MessageService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.stereotype.Controller;

import java.security.Principal;
import java.util.UUID;

@Controller
public class GameEventController {

    private final GameStateService gameStateService;
    private final CombatEngine combatEngine;
    private final TurnManager turnManager;
    private final ActionQueue actionQueue;
    private final SynchronizationService synchronizationService;
    private final MessageService messageService;

    @Autowired
    public GameEventController(GameStateService gameStateService,
                               CombatEngine combatEngine,
                               TurnManager turnManager,
                               ActionQueue actionQueue,
                               SynchronizationService synchronizationService,
                               MessageService messageService) {
        this.gameStateService = gameStateService;
        this.combatEngine = combatEngine;
        this.turnManager = turnManager;
        this.actionQueue = actionQueue;
        this.synchronizationService = synchronizationService;
        this.messageService = messageService;
    }

    @MessageMapping("/game/{gameId}/move")
    public void handleMoveUnit(@DestinationVariable UUID gameId,
                               @Payload MoveRequest request,
                               Principal principal,
                               SimpMessageHeaderAccessor headerAccessor) {
        try {
            UUID playerId = UUID.fromString(principal.getName());
            Game game = gameStateService.getGame(gameId);

            if (game == null) {
                messageService.sendError(playerId, "Game not found");
                return;
            }

            if (!turnManager.isPlayerTurn(gameId, playerId)) {
                messageService.sendError(playerId, "Not your turn");
                return;
            }

            CombatEngine.CombatResult result = combatEngine.moveUnit(game, request.getUnitId(), request.getTargetPosition());

            if (result.isSuccess()) {
                synchronizationService.broadcastCombatResult(gameId, result);
                messageService.sendSuccess(playerId, "Move successful", result);
            } else {
                messageService.sendError(playerId, result.getReason());
            }
        } catch (Exception e) {
            UUID playerId = principal != null ? UUID.fromString(principal.getName()) : null;
            if (playerId != null) {
                messageService.sendError(playerId, "Error processing move: " + e.getMessage());
            }
        }
    }

    @MessageMapping("/game/{gameId}/attack")
    public void handleAttackUnit(@DestinationVariable UUID gameId,
                                 @Payload AttackRequest request,
                                 Principal principal,
                                 SimpMessageHeaderAccessor headerAccessor) {
        try {
            UUID playerId = UUID.fromString(principal.getName());
            Game game = gameStateService.getGame(gameId);

            if (game == null) {
                messageService.sendError(playerId, "Game not found");
                return;
            }

            if (!turnManager.isPlayerTurn(gameId, playerId)) {
                messageService.sendError(playerId, "Not your turn");
                return;
            }

            CombatEngine.CombatResult result = combatEngine.attackUnit(game, request.getAttackerId(), request.getTargetId());

            if (result.isSuccess()) {
                synchronizationService.broadcastCombatResult(gameId, result);
                messageService.sendSuccess(playerId, "Attack successful", result);
            } else {
                messageService.sendError(playerId, result.getReason());
            }
        } catch (Exception e) {
            UUID playerId = principal != null ? UUID.fromString(principal.getName()) : null;
            if (playerId != null) {
                messageService.sendError(playerId, "Error processing attack: " + e.getMessage());
            }
        }
    }

    @MessageMapping("/game/{gameId}/end-turn")
    public void handleEndTurn(@DestinationVariable UUID gameId,
                              Principal principal,
                              SimpMessageHeaderAccessor headerAccessor) {
        try {
            UUID playerId = UUID.fromString(principal.getName());
            Game game = gameStateService.getGame(gameId);

            if (game == null) {
                messageService.sendError(playerId, "Game not found");
                return;
            }

            turnManager.endTurn(gameId, playerId);
            messageService.sendSuccess(playerId, "Turn ended", null);
        } catch (Exception e) {
            UUID playerId = principal != null ? UUID.fromString(principal.getName()) : null;
            if (playerId != null) {
                messageService.sendError(playerId, "Error ending turn: " + e.getMessage());
            }
        }
    }

    @MessageMapping("/game/{gameId}/queue-action")
    public void handleQueueAction(@DestinationVariable UUID gameId,
                                  @Payload ActionQueue.GameAction action,
                                  Principal principal,
                                  SimpMessageHeaderAccessor headerAccessor) {
        try {
            UUID playerId = UUID.fromString(principal.getName());
            Game game = gameStateService.getGame(gameId);

            if (game == null) {
                messageService.sendError(playerId, "Game not found");
                return;
            }

            if (!turnManager.isPlayerTurn(gameId, playerId)) {
                messageService.sendError(playerId, "Not your turn");
                return;
            }

            action.setPlayerId(playerId);
            action.setActionId(UUID.randomUUID());
            action.setTimestamp(System.currentTimeMillis());

            actionQueue.enqueueAction(gameId, action);
            messageService.sendSuccess(playerId, "Action queued", action);
        } catch (Exception e) {
            UUID playerId = principal != null ? UUID.fromString(principal.getName()) : null;
            if (playerId != null) {
                messageService.sendError(playerId, "Error queuing action: " + e.getMessage());
            }
        }
    }

    @MessageMapping("/game/{gameId}/state")
    public void handleRequestState(@DestinationVariable UUID gameId,
                                   Principal principal,
                                   SimpMessageHeaderAccessor headerAccessor) {
        try {
            UUID playerId = UUID.fromString(principal.getName());
            synchronizationService.broadcastGameState(gameId);
        } catch (Exception e) {
            UUID playerId = principal != null ? UUID.fromString(principal.getName()) : null;
            if (playerId != null) {
                messageService.sendError(playerId, "Error requesting state: " + e.getMessage());
            }
        }
    }

    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class MoveRequest {
        private UUID unitId;
        private Position targetPosition;
    }

    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class AttackRequest {
        private UUID attackerId;
        private UUID targetId;
    }
}
