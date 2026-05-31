package com.tacticalwargame.ai.service;

import com.tacticalwargame.ai.communication.MessageConverter;
import com.tacticalwargame.ai.model.Action;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class ActionCommandSender {

    private final MessageConverter messageConverter;
    private final GameEventListener eventListener;

    public void sendAction(String gameId, String playerId, Action action) {
        try {
            String message = messageConverter.convertActionToMessage(gameId, playerId, action);
            eventListener.sendMessage(message);
            log.debug("Sent action: gameId={}, playerId={}, actionType={}, unitId={}",
                    gameId, playerId, action.getType(), action.getUnitId());
        } catch (Exception e) {
            log.error("Failed to send action: gameId={}, playerId={}, action={}",
                    gameId, playerId, action, e);
            throw new RuntimeException("Failed to send action", e);
        }
    }

    public void sendMoveAction(String gameId, String playerId, String unitId, int targetX, int targetY) {
        Action moveAction = Action.move(unitId, new com.tacticalwargame.ai.model.Position(targetX, targetY));
        sendAction(gameId, playerId, moveAction);
    }

    public void sendAttackAction(String gameId, String playerId, String unitId, String targetUnitId, 
                                  int targetX, int targetY) {
        Action attackAction = Action.attack(unitId, targetUnitId, 
                new com.tacticalwargame.ai.model.Position(targetX, targetY));
        sendAction(gameId, playerId, attackAction);
    }

    public void sendDefendAction(String gameId, String playerId, String unitId) {
        Action defendAction = Action.defend(unitId);
        sendAction(gameId, playerId, defendAction);
    }

    public void sendSkipAction(String gameId, String playerId, String unitId) {
        Action skipAction = Action.skip(unitId);
        sendAction(gameId, playerId, skipAction);
    }

    public void sendEndTurn(String gameId, String playerId) {
        try {
            String message = messageConverter.convertEndTurnToMessage(gameId, playerId);
            eventListener.sendMessage(message);
            log.debug("Sent end turn: gameId={}, playerId={}", gameId, playerId);
        } catch (Exception e) {
            log.error("Failed to send end turn: gameId={}, playerId={}", gameId, playerId, e);
        }
    }
}
