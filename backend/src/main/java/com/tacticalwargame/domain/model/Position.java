package com.tacticalwargame.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Position {

    private int x;
    private int y;

    public double distanceTo(Position other) {
        return Math.sqrt(Math.pow(other.x - this.x, 2) + Math.pow(other.y - this.y, 2));
    }

    public int manhattanDistanceTo(Position other) {
        return Math.abs(other.x - this.x) + Math.abs(other.y - this.y);
    }

    public boolean isAdjacentTo(Position other) {
        return manhattanDistanceTo(other) == 1;
    }
}
