package com.joseapo.cobblemonpokedexscan.data;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PokemonResearchKeyTest {
    @Test
    void sameSpeciesWithDifferentFormsHaveDifferentKeys() {
        PokemonResearchKey base = new PokemonResearchKey("cobblemon:pikachu", "normal");
        PokemonResearchKey cosplay = new PokemonResearchKey("cobblemon:pikachu", "cosplay");

        assertNotEquals(base, cosplay);
    }

    @Test
    void sameFormNameForDifferentSpeciesHasDifferentKeys() {
        PokemonResearchKey pikachu = new PokemonResearchKey("cobblemon:pikachu", "normal");
        PokemonResearchKey raichu = new PokemonResearchKey("cobblemon:raichu", "normal");

        assertNotEquals(pikachu, raichu);
    }

    @Test
    void exactTechnicalIdentifiersArePreserved() {
        PokemonResearchKey key = new PokemonResearchKey("example:regional_pokemon", "alola");

        assertEquals("example:regional_pokemon", key.speciesId());
        assertEquals("alola", key.formId());
    }

    @Test
    void blankIdentifiersAreRejectedInsteadOfMergedIntoAnotherEntry() {
        assertThrows(IllegalArgumentException.class,
                () -> new PokemonResearchKey("cobblemon:pikachu", " "));
    }
}
