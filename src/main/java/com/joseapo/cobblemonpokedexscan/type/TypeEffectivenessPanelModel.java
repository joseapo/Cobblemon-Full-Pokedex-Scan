package com.joseapo.cobblemonpokedexscan.type;

import java.util.Collection;
import java.util.List;
import java.util.Objects;

/**
 * Complete, directionally explicit data model for the Pokédex effectiveness
 * panel. Defensive entries are incoming attack types; offensive sections are
 * outgoing move types evaluated independently against every supported target.
 */
public record TypeEffectivenessPanelModel(
        List<TypeEffectivenessViewModel.Group> defensiveGroups,
        List<OffensiveSection> offensiveSections
) {
    public TypeEffectivenessPanelModel {
        defensiveGroups = List.copyOf(defensiveGroups);
        offensiveSections = List.copyOf(offensiveSections);
        if (defensiveGroups.isEmpty() || offensiveSections.isEmpty()) {
            throw new IllegalArgumentException("A panel requires defensive and offensive effectiveness data.");
        }
    }

    public record OffensiveSection(
            String attackingTypeId,
            List<TypeEffectivenessViewModel.Group> groups
    ) {
        public OffensiveSection {
            if (attackingTypeId == null || attackingTypeId.isBlank()) {
                throw new IllegalArgumentException("Attacking type ID cannot be blank.");
            }
            groups = List.copyOf(groups);
            if (groups.isEmpty()) {
                throw new IllegalArgumentException("An offensive section cannot be empty.");
            }
        }
    }

    public static TypeEffectivenessPanelModel fromTypeIds(Collection<String> typeIds) {
        Objects.requireNonNull(typeIds, "typeIds");
        List<String> types = List.copyOf(typeIds);
        if (types.isEmpty() || types.size() > 2) {
            throw new IllegalArgumentException("A Pokémon must have one or two types.");
        }
        if (types.stream().anyMatch(type -> type == null || type.isBlank())
                || types.stream().distinct().count() != types.size()) {
            throw new IllegalArgumentException("Pokémon types must be nonblank and unique.");
        }

        List<OffensiveSection> offensive = types.stream()
                .map(type -> new OffensiveSection(type,
                        TypeEffectivenessViewModel.offensiveGroups(type)))
                .toList();

        return new TypeEffectivenessPanelModel(
                TypeEffectivenessViewModel.defensiveGroups(types),
                offensive
        );
    }
}
