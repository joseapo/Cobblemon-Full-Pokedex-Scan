package com.joseapo.cobblemonpokedexscan.type;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Calculates damage received from one attacking type by a Pokémon with one
 * or two defending types. Data comes from Cobblemon 1.7.3's bundled Showdown 16 chart.
 *
 * Showdown codes are stages: 0 neutral, 1 weakness (+1), 2 resistance (-1),
 * and 3 immunity (checked separately before stages are combined).
 */
public final class TypeEffectivenessCalculator {
    private static final String RESOURCE =
            "/data/cobblemon_full_pokedex_scan/type-effectiveness.json";
    private static final TypeChart CHART = TypeChart.load();

    private TypeEffectivenessCalculator() {
    }

    public enum Multiplier {
        IMMUNE("0×"),
        QUARTER("¼×"),
        HALF("½×"),
        NORMAL("1×"),
        DOUBLE("2×"),
        QUADRUPLE("4×");

        private final String label;

        Multiplier(String label) {
            this.label = label;
        }

        public String label() {
            return label;
        }
    }

    public record Result(boolean immune, int stage, Multiplier multiplier) {
        public String label() {
            return multiplier.label();
        }
    }

    /**
     * Calculates how much damage a move of {@code attackingTypeId} deals to
     * a target with the supplied actual defending type IDs.
     */
    public static Result calculateDamageReceived(
            String attackingTypeId,
            Collection<String> defendingTypeIds
    ) {
        String attack = normalize(attackingTypeId);
        requireKnownType(attack);

        if (defendingTypeIds == null || defendingTypeIds.isEmpty()) {
            throw new IllegalArgumentException("At least one defending type is required.");
        }
        if (defendingTypeIds.size() > 2) {
            throw new IllegalArgumentException("A Pokémon can have at most two defending types.");
        }

        Set<String> defenders = new LinkedHashSet<>();
        for (String rawType : defendingTypeIds) {
            String defender = normalize(rawType);
            requireKnownType(defender);
            if (!defenders.add(defender)) {
                throw new IllegalArgumentException("Duplicate defending type: " + defender);
            }
        }

        // Immunity is not an additive stage. One immune type blocks the attack
        // even if the Pokémon's other type would be weak to it.
        for (String defender : defenders) {
            if (CHART.code(defender, attack) == 3) {
                return new Result(true, 0, Multiplier.IMMUNE);
            }
        }

        int totalStage = 0;
        for (String defender : defenders) {
            int code = CHART.code(defender, attack);
            if (code == 1) {
                totalStage++;
            } else if (code == 2) {
                totalStage--;
            } else if (code != 0) {
                throw new IllegalStateException("Unexpected Showdown damageTaken code: " + code);
            }
        }

        Multiplier multiplier = switch (totalStage) {
            case -2 -> Multiplier.QUARTER;
            case -1 -> Multiplier.HALF;
            case 0 -> Multiplier.NORMAL;
            case 1 -> Multiplier.DOUBLE;
            case 2 -> Multiplier.QUADRUPLE;
            default -> throw new IllegalStateException(
                    "Unexpected effectiveness stage for a dual-type Pokémon: " + totalStage);
        };
        return new Result(false, totalStage, multiplier);
    }

    public static Set<String> supportedTypeIds() {
        return CHART.types;
    }

    private static String normalize(String typeId) {
        if (typeId == null || typeId.isBlank()) {
            throw new IllegalArgumentException("Type ID cannot be null or blank.");
        }
        return typeId.toLowerCase(Locale.ROOT);
    }

    private static void requireKnownType(String typeId) {
        if (!CHART.types.contains(typeId)) {
            throw new IllegalArgumentException("Unknown Cobblemon type ID: " + typeId);
        }
    }

    private record TypeChart(Set<String> types, Map<String, int[]> damageTakenByDefender) {
        private static TypeChart load() {
            try (InputStream stream = TypeEffectivenessCalculator.class.getResourceAsStream(RESOURCE)) {
                if (stream == null) {
                    throw new IllegalStateException("Missing bundled type chart resource: " + RESOURCE);
                }

                JsonObject root = JsonParser.parseReader(
                        new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();

                Set<String> types = new LinkedHashSet<>();
                JsonArray typeArray = root.getAsJsonArray("types");
                for (int i = 0; i < typeArray.size(); i++) {
                    types.add(typeArray.get(i).getAsString());
                }
                if (types.size() != typeArray.size() || types.isEmpty()) {
                    throw new IllegalStateException("Type chart contains duplicate or missing type IDs.");
                }

                JsonObject rows = root.getAsJsonObject("damageTakenByDefender");
                Map<String, int[]> matrix = new LinkedHashMap<>();
                for (String defender : types) {
                    JsonArray row = rows.getAsJsonArray(defender);
                    if (row == null || row.size() != types.size()) {
                        throw new IllegalStateException("Invalid type chart row for: " + defender);
                    }
                    int[] codes = new int[row.size()];
                    for (int i = 0; i < row.size(); i++) {
                        codes[i] = row.get(i).getAsInt();
                        if (codes[i] < 0 || codes[i] > 3) {
                            throw new IllegalStateException("Invalid Showdown code in row: " + defender);
                        }
                    }
                    matrix.put(defender, codes);
                }

                return new TypeChart(
                        Collections.unmodifiableSet(types),
                        Collections.unmodifiableMap(matrix));
            } catch (Exception exception) {
                throw new ExceptionInInitializerError(exception);
            }
        }

        private int code(String defender, String attacker) {
            int index = 0;
            for (String type : types) {
                if (type.equals(attacker)) {
                    return damageTakenByDefender.get(defender)[index];
                }
                index++;
            }
            throw new IllegalArgumentException("Unknown attacking type ID: " + attacker);
        }
    }
}
