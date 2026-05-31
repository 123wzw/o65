package com.tacticalwargame.interfaces.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UnitResponse {

    private UUID unitId;
    private String name;
    private String type;
    private int x;
    private int y;
    private int health;
    private int maxHealth;
    private int attack;
    private int defense;
    private int moveRange;
    private int attackRange;
    private UUID ownerId;
    private String status;
    private boolean hasMoved;
    private boolean hasAttacked;
}
