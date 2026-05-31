package com.tacticalwargame.ai.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class Action {
    private ActionType type;
    private String unitId;
    private Position targetPosition;
    private String targetUnitId;

    public enum ActionType {
        MOVE,
        ATTACK,
        DEFEND,
        SKIP
    }

    public static Action move(String unitId, Position target) {
        return new Action(ActionType.MOVE, unitId, target, null);
    }

    public static Action attack(String unitId, String targetUnitId, Position targetPosition) {
        return new Action(ActionType.ATTACK, unitId, targetPosition, targetUnitId);
    }

    public static Action defend(String unitId) {
        return new Action(ActionType.DEFEND, unitId, null, null);
    }

    public static Action skip(String unitId) {
        return new Action(ActionType.SKIP, unitId, null, null);
    }
}
