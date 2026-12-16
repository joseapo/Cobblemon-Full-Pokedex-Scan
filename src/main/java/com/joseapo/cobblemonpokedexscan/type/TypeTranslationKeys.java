package com.joseapo.cobblemonpokedexscan.type;

/**
 * Stable translation-key builder for type names and effectiveness explanations.
 * Never persist the translated display text; persist only the technical type ID.
 */
public final class TypeTranslationKeys {
    public static final String MOD_ID = "cobblemon_full_pokedex_scan";

    private TypeTranslationKeys() {
    }

    public static String type(String typeId) {
        return "type." + MOD_ID + "." + requireId(typeId);
    }

    public static String effectivenessGroup(String multiplierLabel) {
        return "effectiveness." + MOD_ID + ".group." + requireId(multiplierLabel);
    }

    public static String effectivenessDescription(String multiplierLabel) {
        return "effectiveness." + MOD_ID + ".description." + requireId(multiplierLabel);
    }

    private static String requireId(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Translation key component cannot be null or blank.");
        }
        return value.toLowerCase(java.util.Locale.ROOT)
                .replace("×", "x")
                .replaceAll("[^a-z0-9_.-]", "_");
    }
}
