package com.tacticalwargame.application.combat;

import com.tacticalwargame.domain.model.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Random;

@Service
public class DamageCalculator {

    @Value("${game.combat.base-damage-multiplier:1.0}")
    private double baseDamageMultiplier;

    @Value("${game.combat.critical-hit-chance:0.1}")
    private double criticalHitChance;

    @Value("${game.combat.critical-hit-multiplier:1.5}")
    private double criticalHitMultiplier;

    private final Random random = new Random();

    public DamageResult calculateDamage(Unit attacker, Unit defender,
                                        Terrain defenderTerrain, Weather weather,
                                        double distance, boolean isFlanking) {
        if (attacker.getStatus() == Unit.UnitStatus.DESTROYED ||
                defender.getStatus() == Unit.UnitStatus.DESTROYED) {
            return DamageResult.builder()
                    .valid(false)
                    .reason("One or both units are destroyed")
                    .build();
        }

        double baseDamage = attacker.getAttack();
        double defense = defender.getDefense();

        double terrainBonus = defenderTerrain != null ? defenderTerrain.getDefenseBonus() : 0;
        double coverBonus = defenderTerrain != null ? defenderTerrain.getCoverBonus() : 0;

        double effectiveDefense = defense + terrainBonus;

        double weatherModifier = weather.getDamageModifier();
        double distanceModifier = calculateDistanceModifier(distance, attacker.getAttackRange());
        double flankingModifier = isFlanking ? 1.5 : 1.0;

        boolean isCritical = random.nextDouble() < criticalHitChance;
        double critModifier = isCritical ? criticalHitMultiplier : 1.0;

        double rawDamage = baseDamage * baseDamageMultiplier * weatherModifier *
                distanceModifier * flankingModifier * critModifier;

        double damageReduction = effectiveDefense / (effectiveDefense + 100);
        double finalDamage = rawDamage * (1 - damageReduction);

        double coverReduction = coverBonus / 100.0;
        finalDamage = finalDamage * (1 - coverReduction);

        int finalDamageInt = (int) Math.round(Math.max(0, finalDamage));

        return DamageResult.builder()
                .valid(true)
                .baseDamage(baseDamage)
                .rawDamage(rawDamage)
                .finalDamage(finalDamageInt)
                .isCritical(isCritical)
                .isFlanking(isFlanking)
                .terrainBonus(terrainBonus)
                .coverBonus(coverBonus)
                .weatherModifier(weatherModifier)
                .distanceModifier(distanceModifier)
                .effectiveDefense(effectiveDefense)
                .build();
    }

    private double calculateDistanceModifier(double distance, int attackRange) {
        if (distance <= attackRange * 0.5) {
            return 1.2;
        } else if (distance <= attackRange * 0.8) {
            return 1.0;
        } else if (distance <= attackRange) {
            return 0.8;
        } else {
            return 0.5;
        }
    }

    public int calculateHealingDamage(int damage, Unit defender) {
        if (defender.getStatus() == Unit.UnitStatus.FORTIFIED) {
            return (int) (damage * 0.7);
        }
        return damage;
    }

    public boolean isFlankingAttack(Position attacker, Position defender, Position defenderFacing) {
        int dx = attacker.getX() - defender.getX();
        int dy = attacker.getY() - defender.getY();

        int facingDx = defenderFacing.getX() - defender.getX();
        int facingDy = defenderFacing.getY() - defender.getY();

        double dotProduct = dx * facingDx + dy * facingDy;
        return dotProduct < 0;
    }

    public DamageResult simulateDamage(double baseAttack, double baseDefense,
                                       double terrainBonus, double coverBonus,
                                       Weather weather, double distance, int attackRange) {
        double effectiveDefense = baseDefense + terrainBonus;
        double weatherModifier = weather.getDamageModifier();
        double distanceModifier = calculateDistanceModifier(distance, attackRange);

        boolean isCritical = random.nextDouble() < criticalHitChance;
        double critModifier = isCritical ? criticalHitMultiplier : 1.0;

        double rawDamage = baseAttack * baseDamageMultiplier * weatherModifier *
                distanceModifier * critModifier;

        double damageReduction = effectiveDefense / (effectiveDefense + 100);
        double finalDamage = rawDamage * (1 - damageReduction);

        double coverReduction = coverBonus / 100.0;
        finalDamage = finalDamage * (1 - coverReduction);

        int finalDamageInt = (int) Math.round(Math.max(0, finalDamage));

        return DamageResult.builder()
                .valid(true)
                .baseDamage(baseAttack)
                .rawDamage(rawDamage)
                .finalDamage(finalDamageInt)
                .isCritical(isCritical)
                .terrainBonus(terrainBonus)
                .coverBonus(coverBonus)
                .weatherModifier(weatherModifier)
                .distanceModifier(distanceModifier)
                .effectiveDefense(effectiveDefense)
                .build();
    }

    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class DamageResult {
        private boolean valid;
        private double baseDamage;
        private double rawDamage;
        private int finalDamage;
        private boolean isCritical;
        private boolean isFlanking;
        private double terrainBonus;
        private double coverBonus;
        private double weatherModifier;
        private double distanceModifier;
        private double effectiveDefense;
        private String reason;
    }
}
