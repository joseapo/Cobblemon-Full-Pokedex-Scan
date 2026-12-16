package com.joseapo.cobblemonpokedexscan.type;

import com.cobblemon.mod.common.api.types.ElementalType;
import com.cobblemon.mod.common.pokemon.Pokemon;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Reads the active, form-aware Cobblemon typing and adapts it to stable
 * Showdown IDs used by the bundled type-effectiveness chart.
 *
 * This deliberately reads Pokemon.getTypes(), which delegates to the current
 * FormData. It must not be replaced with species-level typing because that
 * would misread regional and other form-specific type overrides.
 */
public final class PokemonTypeAdapter {
    private PokemonTypeAdapter() {
    }

    /**
     * Returns the current Pokémon form's one or two stable type IDs.
     */
    public static List<String> getTypeIds(Pokemon pokemon) {
        Objects.requireNonNull(pokemon, "pokemon");

        Iterable<ElementalType> activeTypes = Objects.requireNonNull(
                pokemon.getTypes(),
                "Pokemon has no active type collection."
        );

        List<String> typeIds = new ArrayList<>(2);
        for (ElementalType type : activeTypes) {
            Objects.requireNonNull(type, "Pokemon has a null active type.");
            String typeId = type.getShowdownId();
            if (typeId == null || typeId.isBlank()) {
                throw new IllegalStateException("Cobblemon returned an elemental type without a Showdown ID.");
            }
            if (typeIds.contains(typeId)) {
                throw new IllegalStateException("Cobblemon returned a duplicate active type: " + typeId);
            }
            typeIds.add(typeId);
            if (typeIds.size() > 2) {
                throw new IllegalStateException("Cobblemon returned more than two active Pokémon types.");
            }
        }

        if (typeIds.isEmpty()) {
            throw new IllegalStateException("Cobblemon returned no active Pokémon types.");
        }
        return List.copyOf(typeIds);
    }

    /**
     * Calculates damage received by the target Pokémon from one attacking type.
     * The target's current form types are used automatically.
     */
    public static TypeEffectivenessCalculator.Result calculateDamageReceived(
            String attackingTypeId,
            Pokemon defendingPokemon
    ) {
        return TypeEffectivenessCalculator.calculateDamageReceived(
                attackingTypeId,
                getTypeIds(defendingPokemon)
        );
    }

    /**
     * Calculates how each of the attacker's current types affects the target.
     * Each attacking type is evaluated independently; dual-type attacker's
     * types are not multiplied together.
     */
    public static Map<String, TypeEffectivenessCalculator.Result> calculateOffensiveEffectiveness(
            Pokemon attackingPokemon,
            Pokemon defendingPokemon
    ) {
        List<String> attackingTypes = getTypeIds(attackingPokemon);
        List<String> defendingTypes = getTypeIds(defendingPokemon);
        Map<String, TypeEffectivenessCalculator.Result> results = new LinkedHashMap<>();

        for (String attackingType : attackingTypes) {
            results.put(
                    attackingType,
                    TypeEffectivenessCalculator.calculateDamageReceived(attackingType, defendingTypes)
            );
        }
        return Collections.unmodifiableMap(results);
    }
}
