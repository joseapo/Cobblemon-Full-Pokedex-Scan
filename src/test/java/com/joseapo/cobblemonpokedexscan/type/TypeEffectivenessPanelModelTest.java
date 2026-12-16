package com.joseapo.cobblemonpokedexscan.type;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TypeEffectivenessPanelModelTest {
    @Test
    void buildsOneDefensiveSectionAndOneOffensiveSectionPerPokemonType() {
        var model = TypeEffectivenessPanelModel.fromTypeIds(List.of("fire", "flying"));

        assertFalse(model.defensiveGroups().isEmpty());
        assertEquals(List.of("fire", "flying"),
                model.offensiveSections().stream()
                        .map(TypeEffectivenessPanelModel.OffensiveSection::attackingTypeId)
                        .toList());

        for (var section : model.offensiveSections()) {
            int targetTypes = section.groups().stream()
                    .mapToInt(group -> group.entries().size()).sum();
            assertEquals(TypeEffectivenessCalculator.supportedTypeIds().size(), targetTypes);
        }
    }

    @Test
    void defensivePanelCombinesDualTypesButOffensiveTypesRemainSeparate() {
        var model = TypeEffectivenessPanelModel.fromTypeIds(List.of("fire", "flying"));

        var defensiveRock = model.defensiveGroups().stream()
                .flatMap(group -> group.entries().stream())
                .filter(entry -> entry.typeId().equals("rock"))
                .findFirst().orElseThrow();
        assertEquals(TypeEffectivenessCalculator.Multiplier.QUADRUPLE,
                defensiveRock.effectiveness().multiplier());

        assertEquals(2, model.offensiveSections().size());
        assertEquals("fire", model.offensiveSections().get(0).attackingTypeId());
        assertEquals("flying", model.offensiveSections().get(1).attackingTypeId());
    }

    @Test
    void rejectsMissingDuplicateAndExcessiveTypes() {
        assertThrows(IllegalArgumentException.class,
                () -> TypeEffectivenessPanelModel.fromTypeIds(List.of()));
        assertThrows(IllegalArgumentException.class,
                () -> TypeEffectivenessPanelModel.fromTypeIds(List.of("fire", "fire")));
        assertThrows(IllegalArgumentException.class,
                () -> TypeEffectivenessPanelModel.fromTypeIds(List.of("fire", "flying", "water")));
    }
}
