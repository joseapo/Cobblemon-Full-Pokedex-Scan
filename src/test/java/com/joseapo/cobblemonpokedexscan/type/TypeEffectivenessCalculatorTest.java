package com.joseapo.cobblemonpokedexscan.type;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TypeEffectivenessCalculatorTest {
    @Test
    void charizardFireFlyingDefensiveExamplesMatchExpectedMultipliers() {
        assertMultiplier("rock", List.of("fire", "flying"), TypeEffectivenessCalculator.Multiplier.QUADRUPLE);
        assertMultiplier("water", List.of("fire", "flying"), TypeEffectivenessCalculator.Multiplier.DOUBLE);
        assertMultiplier("electric", List.of("fire", "flying"), TypeEffectivenessCalculator.Multiplier.DOUBLE);
        assertMultiplier("fire", List.of("fire", "flying"), TypeEffectivenessCalculator.Multiplier.HALF);
        assertMultiplier("fairy", List.of("fire", "flying"), TypeEffectivenessCalculator.Multiplier.HALF);
        assertMultiplier("grass", List.of("fire", "flying"), TypeEffectivenessCalculator.Multiplier.QUARTER);
        assertMultiplier("bug", List.of("fire", "flying"), TypeEffectivenessCalculator.Multiplier.QUARTER);
        assertMultiplier("ground", List.of("fire", "flying"), TypeEffectivenessCalculator.Multiplier.IMMUNE);
    }

    @Test
    void alolanNinetalesIceFairyUsesItsOwnFormTypes() {
        assertMultiplier("steel", List.of("ice", "fairy"), TypeEffectivenessCalculator.Multiplier.QUADRUPLE);
        assertMultiplier("fire", List.of("ice", "fairy"), TypeEffectivenessCalculator.Multiplier.DOUBLE);
        assertMultiplier("dragon", List.of("ice", "fairy"), TypeEffectivenessCalculator.Multiplier.IMMUNE);
        assertMultiplier("fighting", List.of("ice", "fairy"), TypeEffectivenessCalculator.Multiplier.NORMAL);
    }

    @Test
    void kantonianNinetalesFireUsesItsOwnFormTypes() {
        assertMultiplier("rock", List.of("fire"), TypeEffectivenessCalculator.Multiplier.DOUBLE);
        assertMultiplier("water", List.of("fire"), TypeEffectivenessCalculator.Multiplier.DOUBLE);
        assertMultiplier("grass", List.of("fire"), TypeEffectivenessCalculator.Multiplier.HALF);
        assertMultiplier("fire", List.of("fire"), TypeEffectivenessCalculator.Multiplier.HALF);
        assertMultiplier("ground", List.of("fire"), TypeEffectivenessCalculator.Multiplier.DOUBLE);
    }

    @Test
    void offensiveAndDefensiveDirectionsAreNotConfused() {
        // Fire attacks Grass for double damage.
        assertMultiplier("fire", List.of("grass"), TypeEffectivenessCalculator.Multiplier.DOUBLE);
        // Grass attacks Fire for half damage.
        assertMultiplier("grass", List.of("fire"), TypeEffectivenessCalculator.Multiplier.HALF);
    }

    @Test
    void immunityCannotBeCancelledByWeaknessOnSecondType() {
        var result = TypeEffectivenessCalculator.calculateDamageReceived(
                "electric", List.of("ground", "flying"));

        assertTrue(result.immune());
        assertEquals(TypeEffectivenessCalculator.Multiplier.IMMUNE, result.multiplier());
        assertEquals("0×", result.label());
    }

    @Test
    void rejectsUnknownAndInvalidTypeSets() {
        assertThrows(IllegalArgumentException.class,
                () -> TypeEffectivenessCalculator.calculateDamageReceived("stellar", List.of("fire")));
        assertThrows(IllegalArgumentException.class,
                () -> TypeEffectivenessCalculator.calculateDamageReceived("fire", List.of()));
        assertThrows(IllegalArgumentException.class,
                () -> TypeEffectivenessCalculator.calculateDamageReceived("fire", List.of("fire", "fire")));
        assertThrows(IllegalArgumentException.class,
                () -> TypeEffectivenessCalculator.calculateDamageReceived(
                        "fire", List.of("fire", "water", "grass")));
    }

    private static void assertMultiplier(
            String attack,
            List<String> defense,
            TypeEffectivenessCalculator.Multiplier expected
    ) {
        var result = TypeEffectivenessCalculator.calculateDamageReceived(attack, defense);
        assertEquals(expected, result.multiplier(),
                () -> attack + " against " + defense + " should be " + expected.label());
    }
}
