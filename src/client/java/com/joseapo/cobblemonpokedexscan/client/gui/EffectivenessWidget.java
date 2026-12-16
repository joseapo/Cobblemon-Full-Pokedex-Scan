package com.joseapo.cobblemonpokedexscan.client.gui;

import com.cobblemon.mod.common.client.gui.pokedex.widgets.InfoTextScrollWidget;
import com.joseapo.cobblemonpokedexscan.type.TypeEffectivenessPanelModel;
import com.joseapo.cobblemonpokedexscan.type.TypeEffectivenessViewModel;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/** Scrollable view for one direction of type effectiveness at a time. */
public final class EffectivenessWidget extends InfoTextScrollWidget {
    public enum View {
        OVERVIEW,
        DAMAGE_RECEIVED,
        DAMAGE_DEALT
    }

    private static final String ROOT = "screen.cobblemon_full_pokedex_scan.types.";
    private static final String GROUP_ROOT = "effectiveness.cobblemon_full_pokedex_scan.";
    private static final String TYPE_ROOT = "type.cobblemon_full_pokedex_scan.";

    public EffectivenessWidget(int x, int y, Collection<String> typeIds, View view, String pokemonName) {
        super(x, y);
        setText(buildLines(typeIds, view, pokemonName));
    }

    public EffectivenessWidget(int x, int y, List<String> lines) {
        super(x, y);
        setText(List.copyOf(lines));
    }

    static List<String> buildLines(Collection<String> typeIds, View view, String pokemonName) {
        Objects.requireNonNull(typeIds, "typeIds");
        Objects.requireNonNull(view, "view");
        List<String> lines = new ArrayList<>();
        if (typeIds.isEmpty()) {
            lines.add("");
            lines.add(translated(ROOT + "unknown"));
            return List.copyOf(lines);
        }

        TypeEffectivenessPanelModel model = TypeEffectivenessPanelModel.fromTypeIds(typeIds);
        if (view == View.OVERVIEW) {
            return List.of();
        } else if (view == View.DAMAGE_RECEIVED) {
            lines.add(translated(ROOT + "damage_received"));
            lines.add(pokemonName + " — " + typeIds.stream().map(t -> translated(TYPE_ROOT + t)).collect(Collectors.joining(" / ")));
            lines.add(translated(ROOT + "damage_note"));
            appendGroups(lines, model.defensiveGroups(), false);
        } else {
            lines.add(translated(ROOT + "damage_dealt"));
            lines.add(pokemonName + " — " + typeIds.stream().map(t -> translated(TYPE_ROOT + t)).collect(Collectors.joining(" / ")));
            lines.add(translated(ROOT + "damage_note"));
            lines.add(translated(ROOT + "offensive_single_type"));
            for (TypeEffectivenessPanelModel.OffensiveSection section : model.offensiveSections()) {
                lines.add(translated(ROOT + "attacks_of_type") + ": "
                        + translated(TYPE_ROOT + section.attackingTypeId()));
                appendGroups(lines, section.groups(), true);
            }
        }
        return List.copyOf(lines);
    }

    private static void appendGroups(
            List<String> lines,
            List<TypeEffectivenessViewModel.Group> groups,
            boolean offensive
    ) {
        for (TypeEffectivenessViewModel.Group group : groups) {
            String category = multiplierCategory(group.multiplier(), offensive);
            String types = group.entries().stream()
                    .map(entry -> translated(TYPE_ROOT + entry.typeId()))
                    .collect(Collectors.joining(", "));
            lines.add(types + " — " + group.multiplier().label() + " — "
                    + translated(GROUP_ROOT + category));
        }
    }

    private static String multiplierCategory(
            com.joseapo.cobblemonpokedexscan.type.TypeEffectivenessCalculator.Multiplier multiplier,
            boolean offensive
    ) {
        String direction = offensive ? "offensive." : "defensive.";
        String category = switch (multiplier) {
            case IMMUNE -> "immune";
            case QUARTER -> "quarter";
            case HALF -> "half";
            case NORMAL -> "normal";
            case DOUBLE -> "double";
            case QUADRUPLE -> "quadruple";
        };
        return direction + category;
    }

    private static String translated(String key) {
        return Text.translatable(key).getString();
    }
}
