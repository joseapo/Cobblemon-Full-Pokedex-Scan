package com.joseapo.cobblemonpokedexscan.type;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Builds presentation-ready groups for the Pokédex without mixing UI
 * localization or rendering concerns into the effectiveness calculator.
 *
 * Defensive groups answer: "Which attack types hurt this Pokémon, and how much?"
 * Offensive groups answer: "How effective are this Pokémon's types when attacking?"
 */
public final class TypeEffectivenessViewModel {
    private static final List<TypeEffectivenessCalculator.Multiplier> DISPLAY_ORDER = List.of(
            TypeEffectivenessCalculator.Multiplier.QUADRUPLE,
            TypeEffectivenessCalculator.Multiplier.DOUBLE,
            TypeEffectivenessCalculator.Multiplier.NORMAL,
            TypeEffectivenessCalculator.Multiplier.HALF,
            TypeEffectivenessCalculator.Multiplier.QUARTER,
            TypeEffectivenessCalculator.Multiplier.IMMUNE
    );

    private TypeEffectivenessViewModel() {
    }

    public record TypeEntry(
            String typeId,
            TypeEffectivenessCalculator.Result effectiveness
    ) {
        public TypeEntry {
            if (typeId == null || typeId.isBlank()) {
                throw new IllegalArgumentException("Type ID cannot be null or blank.");
            }
            Objects.requireNonNull(effectiveness, "effectiveness");
        }
    }

    public record Group(
            TypeEffectivenessCalculator.Multiplier multiplier,
            List<TypeEntry> entries
    ) {
        public Group {
            Objects.requireNonNull(multiplier, "multiplier");
            entries = List.copyOf(entries);
            if (entries.isEmpty()) {
                throw new IllegalArgumentException("An effectiveness group cannot be empty.");
            }
            for (TypeEntry entry : entries) {
                if (entry.effectiveness().multiplier() != multiplier) {
                    throw new IllegalArgumentException("Group contains an entry with a different multiplier.");
                }
            }
        }

        public String multiplierLabel() {
            return multiplier.label();
        }
    }

    /**
     * Groups all supported attacking types by the damage they deal to a
     * Pokémon with the supplied current defending types.
     */
    public static List<Group> defensiveGroups(Collection<String> defendingTypeIds) {
        Objects.requireNonNull(defendingTypeIds, "defendingTypeIds");
        EnumMap<TypeEffectivenessCalculator.Multiplier, List<TypeEntry>> grouped =
                new EnumMap<>(TypeEffectivenessCalculator.Multiplier.class);

        for (String attackingType : TypeEffectivenessCalculator.supportedTypeIds()) {
            var result = TypeEffectivenessCalculator.calculateDamageReceived(
                    attackingType, defendingTypeIds);
            grouped.computeIfAbsent(result.multiplier(), ignored -> new ArrayList<>())
                    .add(new TypeEntry(attackingType, result));
        }
        return toOrderedGroups(grouped);
    }

    /**
     * Groups the attacker's one or two types by their effectiveness against
     * the supplied defending types. The attacker's types are evaluated
     * independently, never multiplied together.
     */
    public static List<Group> offensiveGroups(
            Collection<String> attackingTypeIds,
            Collection<String> defendingTypeIds
    ) {
        Objects.requireNonNull(attackingTypeIds, "attackingTypeIds");
        Objects.requireNonNull(defendingTypeIds, "defendingTypeIds");
        if (attackingTypeIds.isEmpty() || attackingTypeIds.size() > 2) {
            throw new IllegalArgumentException("One or two attacking types are required.");
        }

        EnumMap<TypeEffectivenessCalculator.Multiplier, List<TypeEntry>> grouped =
                new EnumMap<>(TypeEffectivenessCalculator.Multiplier.class);
        for (String attackingType : attackingTypeIds) {
            var result = TypeEffectivenessCalculator.calculateDamageReceived(
                    attackingType, defendingTypeIds);
            grouped.computeIfAbsent(result.multiplier(), ignored -> new ArrayList<>())
                    .add(new TypeEntry(attackingType, result));
        }
        return toOrderedGroups(grouped);
    }

    private static List<Group> toOrderedGroups(
            Map<TypeEffectivenessCalculator.Multiplier, List<TypeEntry>> grouped
    ) {
        List<Group> result = new ArrayList<>();
        for (var multiplier : DISPLAY_ORDER) {
            List<TypeEntry> entries = grouped.get(multiplier);
            if (entries != null && !entries.isEmpty()) {
                result.add(new Group(multiplier, entries));
            }
        }
        return Collections.unmodifiableList(result);
    }
}
