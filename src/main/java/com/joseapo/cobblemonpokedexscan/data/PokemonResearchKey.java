package com.joseapo.cobblemonpokedexscan.data;

import com.cobblemon.mod.common.pokemon.FormData;
import com.cobblemon.mod.common.pokemon.Pokemon;
import com.cobblemon.mod.common.pokemon.Species;
import com.cobblemon.mod.common.pokedex.scanner.PokedexEntityData;

import java.util.Objects;

/**
 * Stable identity for one species/form Pokédex entry.
 *
 * The species identifier is the namespaced resource identifier. The form
 * identifier is Cobblemon's raw internal form name, not a translated label.
 */
public record PokemonResearchKey(String speciesId, String formId) {
    public PokemonResearchKey {
        speciesId = requireText(speciesId, "speciesId");
        formId = requireText(formId, "formId");
    }

    /**
     * Creates a key for the species/form Cobblemon presents for this scan.
     * Apparent values are intentional so disguise data is not bypassed.
     */
    public static PokemonResearchKey from(PokedexEntityData data) {
        Objects.requireNonNull(data, "data");

        Species species = Objects.requireNonNull(
                data.getApparentSpecies(),
                "Scanned data has no apparent species."
        );
        FormData form = Objects.requireNonNull(
                data.getApparentForm(),
                "Scanned data has no apparent form."
        );

        return new PokemonResearchKey(
                Objects.requireNonNull(
                        species.getResourceIdentifier(),
                        "Species has no resource identifier."
                ).toString(),
                form.getName()
        );
    }

    /**
     * Creates a key from the actual Pokémon data for captures and completed trades.
     * Unlike the scan factory, this intentionally does not use apparent/disguise identity.
     */
    public static PokemonResearchKey from(Pokemon pokemon) {
        Objects.requireNonNull(pokemon, "pokemon");

        Species species = Objects.requireNonNull(pokemon.getSpecies(), "Pokemon has no species.");
        FormData form = Objects.requireNonNull(pokemon.getForm(), "Pokemon has no form.");

        return new PokemonResearchKey(
                Objects.requireNonNull(
                        species.getResourceIdentifier(),
                        "Species has no resource identifier."
                ).toString(),
                form.getName()
        );
    }

    private static String requireText(String value, String fieldName) {
        Objects.requireNonNull(value, fieldName);
        if (value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " must not be blank.");
        }
        return value;
    }
}
