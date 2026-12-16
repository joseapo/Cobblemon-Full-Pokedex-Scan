package com.joseapo.cobblemonpokedexscan.type;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TypeTranslationKeysTest {
    @Test
    void typeIdsBecomeStableTranslationKeysWithoutChangingStoredIds() {
        assertEquals("type.cobblemon_full_pokedex_scan.ground",
                TypeTranslationKeys.type("GROUND"));
        assertEquals("type.cobblemon_full_pokedex_scan.rock",
                TypeTranslationKeys.type("rock"));
        assertThrows(IllegalArgumentException.class, () -> TypeTranslationKeys.type("rock type"));
    }

    @Test
    void everyMultiplierUsesTheMatchingLocaleKeySuffix() {
        assertEquals("effectiveness.cobblemon_full_pokedex_scan.group.4x",
                TypeTranslationKeys.effectivenessGroup(TypeEffectivenessCalculator.Multiplier.QUADRUPLE));
        assertEquals("effectiveness.cobblemon_full_pokedex_scan.group.2x",
                TypeTranslationKeys.effectivenessGroup(TypeEffectivenessCalculator.Multiplier.DOUBLE));
        assertEquals("effectiveness.cobblemon_full_pokedex_scan.group.1x",
                TypeTranslationKeys.effectivenessGroup(TypeEffectivenessCalculator.Multiplier.NORMAL));
        assertEquals("effectiveness.cobblemon_full_pokedex_scan.group.0_5x",
                TypeTranslationKeys.effectivenessGroup(TypeEffectivenessCalculator.Multiplier.HALF));
        assertEquals("effectiveness.cobblemon_full_pokedex_scan.group.0_25x",
                TypeTranslationKeys.effectivenessGroup(TypeEffectivenessCalculator.Multiplier.QUARTER));
        assertEquals("effectiveness.cobblemon_full_pokedex_scan.group.0x",
                TypeTranslationKeys.effectivenessGroup(TypeEffectivenessCalculator.Multiplier.IMMUNE));
        assertEquals("effectiveness.cobblemon_full_pokedex_scan.description.0x",
                TypeTranslationKeys.effectivenessDescription(TypeEffectivenessCalculator.Multiplier.IMMUNE));
    }
}
