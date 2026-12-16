package com.joseapo.cobblemonpokedexscan.client.gui;

import com.cobblemon.mod.common.api.moves.MoveTemplate;
import com.cobblemon.mod.common.api.pokemon.moves.Learnset;
import com.cobblemon.mod.common.client.gui.pokedex.widgets.InfoTextScrollWidget;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Scrollable level-up move reference for the selected Pokédex form.
 *
 * The level is taken from Cobblemon's Learnset map, not inferred from the
 * move template. FormData.moves already applies Cobblemon's species fallback.
 */
public final class MovesWidget extends InfoTextScrollWidget {
    private static final String ROOT = "screen.cobblemon_full_pokedex_scan.moves.";

    public MovesWidget(int x, int y, Learnset learnset) {
        super(x, y);
        setText(buildLines(learnset));
    }

    static List<String> buildLines(Learnset learnset) {
        List<String> lines = new ArrayList<>();
        if (learnset == null || learnset.getLevelUpMoves().isEmpty()) {
            lines.add(translated(ROOT + "empty"));
            return List.copyOf(lines);
        }

        List<Map.Entry<Integer, ? extends List<MoveTemplate>>> levels =
                new ArrayList<>(learnset.getLevelUpMoves().entrySet());
        levels.sort(Comparator.comparingInt(Map.Entry::getKey));

        for (Map.Entry<Integer, ? extends List<MoveTemplate>> level : levels) {
            if (level.getKey() > 100) {
                continue;
            }
            for (MoveTemplate move : level.getValue()) {
                lines.add(translated(ROOT + "level", level.getKey())
                        + " · " + move.getDisplayName().getString());
                lines.add("  " + translated(ROOT + "type") + ": "
                        + move.getElementalType().getShowdownId()
                        + " · " + translated(ROOT + "category") + ": "
                        + move.getDamageCategory().toString());
                lines.add("  " + translated(ROOT + "power") + ": "
                        + number(move.getPower())
                        + " · " + translated(ROOT + "accuracy") + ": "
                        + number(move.getAccuracy())
                        + " · " + translated(ROOT + "pp") + ": "
                        + move.getPp() + "/" + move.getMaxPp());
                lines.add("");
            }
        }

        if (lines.isEmpty()) {
            lines.add(translated(ROOT + "empty"));
        }
        return List.copyOf(lines);
    }

    private static String translated(String key, Object... args) {
        return Text.translatable(key, args).getString();
    }

    private static String number(double value) {
        return value <= 0 ? "—" : (value == Math.rint(value)
                ? Long.toString((long) value)
                : Double.toString(value));
    }
}
