package com.joseapo.cobblemonpokedexscan.client.gui;

import com.cobblemon.mod.common.client.gui.pokedex.widgets.InfoTextScrollWidget;
import com.joseapo.cobblemonpokedexscan.type.TypeEffectivenessCalculator;
import com.joseapo.cobblemonpokedexscan.type.TypeEffectivenessPanelModel;
import com.joseapo.cobblemonpokedexscan.type.TypeEffectivenessViewModel;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Scrollable, localized presentation of the selected form's type matchups.
 *
 * Defensive groups describe damage received. Each offensive group is kept
 * separate by attacking type so dual-type Pokémon are never conflated.
 */
public final class EffectivenessWidget extends InfoTextScrollWidget {
    private static final String ROOT = "screen.cobblemon_full_pokedex_scan.types.";
    private static final String GROUP_ROOT = "effectiveness.cobblemon_full_pokedex_scan.group.";
    private static final String TYPE_ROOT = "type.cobblemon_full_pokedex_scan.";

    public EffectivenessWidget(int x, int y, Collection<String> typeIds) {
        super(x, y);
        setText(buildLines(typeIds));
    }

    static List<String> buildLines(Collection<String> typeIds) {
        Objects.requireNonNull(typeIds, "typeIds");
        TypeEffectivenessPanelModel model = TypeEffectivenessPanelModel.fromTypeIds(typeIds);
        List<String> lines = new ArrayList<>();

        lines.add(translated(ROOT + "defensive"));
        appendGroups(lines, model.defensiveGroups());

        lines.add("");
        lines.add(translated(ROOT + "offensive"));
        for (TypeEffectivenessPanelModel.OffensiveSection section : model.offensiveSections()) {
            lines.add(translated(TYPE_ROOT + section.attackingTypeId()));
            appendGroups(lines, section.groups());
        }

        lines.add("");
        lines.add(translated(ROOT + "legend"));
        return List.copyOf(lines);
    }

    private static void appendGroups(
            List<String> lines,
            List<TypeEffectivenessViewModel.Group> groups
    ) {
        for (TypeEffectivenessViewModel.Group group : groups) {
            String multiplierKey = switch (group.multiplier()) {
                case QUADRUPLE -> "4x";
                case DOUBLE -> "2x";
                case NORMAL -> "1x";
                case HALF -> "0_5x";
                case QUARTER -> "0_25x";
                case IMMUNE -> "0x";
            };
            String types = group.entries().stream()
                    .map(entry -> translated(TYPE_ROOT + entry.typeId()))
                    .collect(Collectors.joining(", "));
            lines.add(translated(GROUP_ROOT + multiplierKey) + ": " + types);
        }
    }

    private static String translated(String key) {
        return Component.translatable(key).getString();
    }
}
