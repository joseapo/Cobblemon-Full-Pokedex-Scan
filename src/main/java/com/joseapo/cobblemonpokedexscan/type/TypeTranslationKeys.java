package com.joseapo.cobblemonpokedexscan.type;

import java.util.Objects;

/**
 * Stable translation-key builder for type names and effectiveness explanations.
 * Never persist the translated display text; persist only the technical type ID.
 */
public final class TypeTranslationKeys {
    public static final String MOD_ID = "cobblemon_full_pokedex_scan";

    private TypeTranslationKeys() {
    }

    public static String type(String typeId) {
        return "type." + MOD_ID + "." + requireTypeId(typeId);
    }

    public static String effectivenessGroup(TypeEffectivenessCalculator.Multiplier multiplier) {
        return "effectiveness." + MOD_ID + ".group." + multiplierId(multiplier);
    }

    public static String effectivenessDescription(TypeEffectivenessCalculator.Multiplier multiplier) {
        return "effectiveness." + MOD_ID + ".description." + multiplierId(multiplier);
    }

    private static String multiplierId(TypeEffectivenessCalculator.Multiplier multiplier) {
        Objects.requireNonNull(multiplier, "multiplier");
        return switch (multiplier) {
            case QUADRUPLE -> "4x";
            case DOUBLE -> "2x";
            case NORMAL -> "1x";
            case HALF -> "0_5x";
            case QUARTER -> "0_25x";
            case IMMUNE -> "0x";
        };
    }

    private static String requireTypeId(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Type ID cannot be null or blank.");
        }
        String normalized = value.toLowerCase(java.util.Locale.ROOT);
        if (!normalized.matches("[a-z0-9_.-]+")) {
            throw new IllegalArgumentException("Type ID contains unsupported characters.");
        }
        return normalized;
    }
}
