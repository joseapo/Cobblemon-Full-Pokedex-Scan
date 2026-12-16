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
 * Reads form-aware Cobblemon typing and adapts it to stable Showdown IDs.
 */
public final class PokemonTypeAdapter {
    private PokemonTypeAdapter() {
    }

    /** Returns the current Pokémon form's one or two stable type IDs. */
    public static List<String> getTypeIds(Pokemon pokemon) {
        Objects.requireNonNull(pokemon, "pokemon");
        return getTypeIds(Objects.requireNonNull(
                pokemon.getTypes(), "Pokemon has no active type collection."));
    }

    /**
     * Adapts a Cobblemon FormData/Pokemon type iterable without needing a
     * spawned Pokémon. This is the preferred input for static Pokédex entries.
     */
    public static List<String> getTypeIds(Iterable<ElementalType> types) {
        Objects.requireNonNull(types, "types");
        List<String> typeIds = new ArrayList<>(2);
        for (ElementalType type : types) {
            Objects.requireNonNull(type, "Cobblemon returned a null elemental type.");
            String typeId = type.getShowdownId();
            if (typeId == null || typeId.isBlank()) {
                throw new IllegalStateException("Cobblemon returned an elemental type without a Showdown ID.");
            }
            if (typeIds.contains(typeId)) {
                throw new IllegalStateException("Cobblemon returned a duplicate type: " + typeId);
            }
            typeIds.add(typeId);
            if (typeIds.size() > 2) {
                throw new IllegalStateException("Cobblemon returned more than two Pokémon types.");
            }
        }
        if (typeIds.isEmpty()) {
            throw new IllegalStateException("Cobblemon returned no Pokémon types.");
        }
        return List.copyOf(typeIds);
    }

    public static TypeEffectivenessCalculator.Result calculateDamageReceived(
            String attackingTypeId, Pokemon defendingPokemon) {
        return TypeEffectivenessCalculator.calculateDamageReceived(
                attackingTypeId, getTypeIds(defendingPokemon));
    }

    public static Map<String, TypeEffectivenessCalculator.Result> calculateOffensiveEffectiveness(
            Pokemon attackingPokemon, Pokemon defendingPokemon) {
        List<String> defendingTypes = getTypeIds(defendingPokemon);
        Map<String, TypeEffectivenessCalculator.Result> results = new LinkedHashMap<>();
        for (String attackingType : getTypeIds(attackingPokemon)) {
            results.put(attackingType,
                    TypeEffectivenessCalculator.calculateDamageReceived(attackingType, defendingTypes));
        }
        return Collections.unmodifiableMap(results);
    }
}
