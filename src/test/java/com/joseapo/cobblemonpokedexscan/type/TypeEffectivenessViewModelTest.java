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
                        TypeEffectivenessCalculator.Multiplier.IMMUNE,
                        TypeEffectivenessCalculator.Multiplier.QUADRUPLE,
                        TypeEffectivenessCalculator.Multiplier.DOUBLE,
                        TypeEffectivenessCalculator.Multiplier.NORMAL,
                        TypeEffectivenessCalculator.Multiplier.HALF,
                        TypeEffectivenessCalculator.Multiplier.QUARTER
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
    void offensiveGroupsShowEveryDefendingTypeForOneAttackingType() {
        var groups = TypeEffectivenessViewModel.offensiveGroups("fire");

        assertEquals(
                TypeEffectivenessCalculator.supportedTypeIds().size(),
                groups.stream().mapToInt(group -> group.entries().size()).sum()
        );

        Map<TypeEffectivenessCalculator.Multiplier, List<String>> typesByMultiplier =
                groups.stream().collect(Collectors.toMap(
                        TypeEffectivenessViewModel.Group::multiplier,
                        group -> group.entries().stream()
                                .map(TypeEffectivenessViewModel.TypeEntry::typeId)
                                .toList()
                ));

        assertTrue(typesByMultiplier.get(TypeEffectivenessCalculator.Multiplier.DOUBLE)
                .containsAll(List.of("grass", "bug", "steel", "ice")));
        assertTrue(typesByMultiplier.get(TypeEffectivenessCalculator.Multiplier.HALF)
                .containsAll(List.of("fire", "water", "rock", "dragon")));
    }

    @Test
    void normalTypeOffenseShowsGhostImmunityAndRockSteelResistance() {
        var groups = TypeEffectivenessViewModel.offensiveGroups("normal");

        Map<TypeEffectivenessCalculator.Multiplier, List<String>> typesByMultiplier =
                groups.stream().collect(Collectors.toMap(
                        TypeEffectivenessViewModel.Group::multiplier,
                        group -> group.entries().stream()
                                .map(TypeEffectivenessViewModel.TypeEntry::typeId)
                                .toList()
                ));

        assertEquals(List.of("ghost"),
                typesByMultiplier.get(TypeEffectivenessCalculator.Multiplier.IMMUNE));
        assertTrue(typesByMultiplier.get(TypeEffectivenessCalculator.Multiplier.HALF)
                .containsAll(List.of("rock", "steel")));
        assertTrue(typesByMultiplier.get(TypeEffectivenessCalculator.Multiplier.NORMAL)
                .contains("bug"));
        assertEquals(TypeEffectivenessCalculator.Multiplier.IMMUNE,
                groups.get(0).multiplier());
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

    @Test
    void offensiveGroupsContainEverySupportedTargetTypeExactlyOnce() {
        var groups = TypeEffectivenessViewModel.offensiveGroups("flying");
        List<String> displayedTypes = groups.stream()
                .flatMap(group -> group.entries().stream())
                .map(TypeEffectivenessViewModel.TypeEntry::typeId)
                .toList();

        assertEquals(TypeEffectivenessCalculator.supportedTypeIds().size(), displayedTypes.size());
        assertEquals(TypeEffectivenessCalculator.supportedTypeIds(), java.util.Set.copyOf(displayedTypes));
    }

    @Test
    void unknownOffensiveTypeIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> TypeEffectivenessViewModel.offensiveGroups("not-a-type"));
    }
}
