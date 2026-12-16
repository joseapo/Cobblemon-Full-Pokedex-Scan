package com.joseapo.cobblemonpokedexscan.type;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TypeEffectivenessViewModelTest {
    @Test
    void defensiveGroupsAreClearAndOrderedFromStrongWeaknessToImmunity() {
        var groups = TypeEffectivenessViewModel.defensiveGroups(List.of("fire", "flying"));

        assertEquals(
                List.of(
                        TypeEffectivenessCalculator.Multiplier.QUADRUPLE,
                        TypeEffectivenessCalculator.Multiplier.DOUBLE,
                        TypeEffectivenessCalculator.Multiplier.NORMAL,
                        TypeEffectivenessCalculator.Multiplier.HALF,
                        TypeEffectivenessCalculator.Multiplier.QUARTER,
                        TypeEffectivenessCalculator.Multiplier.IMMUNE
                ),
                groups.stream().map(TypeEffectivenessViewModel.Group::multiplier).toList()
        );

        Map<TypeEffectivenessCalculator.Multiplier, List<String>> typesByMultiplier =
                groups.stream().collect(Collectors.toMap(
                        TypeEffectivenessViewModel.Group::multiplier,
                        group -> group.entries().stream()
                                .map(TypeEffectivenessViewModel.TypeEntry::typeId)
                                .toList()
                ));

        assertTrue(typesByMultiplier.get(TypeEffectivenessCalculator.Multiplier.QUADRUPLE)
                .contains("rock"));
        assertTrue(typesByMultiplier.get(TypeEffectivenessCalculator.Multiplier.QUARTER)
                .containsAll(List.of("grass", "bug")));
        assertTrue(typesByMultiplier.get(TypeEffectivenessCalculator.Multiplier.IMMUNE)
                .contains("ground"));
    }

    @Test
    void offensiveGroupsKeepAttackingTypesIndependent() {
        var groups = TypeEffectivenessViewModel.offensiveGroups(
                List.of("fire", "flying"), List.of("grass", "steel"));

        assertEquals(2, groups.size());
        assertEquals(TypeEffectivenessCalculator.Multiplier.QUADRUPLE,
                groups.get(0).multiplier());
        assertEquals(List.of("fire"), groups.get(0).entries().stream()
                .map(TypeEffectivenessViewModel.TypeEntry::typeId).toList());
        assertEquals(TypeEffectivenessCalculator.Multiplier.NORMAL,
                groups.get(1).multiplier());
        assertEquals(List.of("flying"), groups.get(1).entries().stream()
                .map(TypeEffectivenessViewModel.TypeEntry::typeId).toList());
    }

    @Test
    void emptyOffensiveTypeSetIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> TypeEffectivenessViewModel.offensiveGroups(List.of(), List.of("grass")));
    }

    @Test
    void defensiveGroupsContainEverySupportedTypeExactlyOnce() {
        var groups = TypeEffectivenessViewModel.defensiveGroups(List.of("fire", "flying"));
        List<String> displayedTypes = groups.stream()
                .flatMap(group -> group.entries().stream())
                .map(TypeEffectivenessViewModel.TypeEntry::typeId)
                .toList();

        assertEquals(TypeEffectivenessCalculator.supportedTypeIds().size(), displayedTypes.size());
        assertEquals(TypeEffectivenessCalculator.supportedTypeIds(), java.util.Set.copyOf(displayedTypes));
    }
}
