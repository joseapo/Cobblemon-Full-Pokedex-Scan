package com.joseapo.cobblemonpokedexscan.client;

import com.joseapo.cobblemonpokedexscan.data.PokemonResearchKey;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class ClientProgressSnapshotTest {
    @Test
    void scannedFormIsRecognizedWithoutMarkingItCaught() {
        ClientProgressState state = new ClientProgressState(
                Set.of(new PokemonResearchKey("cobblemon:raichu", "alolan")), Set.of());

        assertTrue(state.hasScannedForm("cobblemon:raichu", Set.of("alolan")));
        assertFalse(state.hasScannedForm("cobblemon:raichu", Set.of("normal")));
        assertFalse(state.hasCaughtForm("cobblemon:raichu", Set.of("alolan")));
    }

    @Test
    void unknownFormIsNotRecognized() {
        ClientProgressState state = new ClientProgressState(Set.of(), Set.of());

        assertFalse(state.hasScannedForm("cobblemon:raichu", Set.of("alolan")));
        assertFalse(state.hasCaughtForm("cobblemon:raichu", Set.of("alolan")));
    }

    @Test
    void caughtFormIsRecognizedIndependentlyFromScannedForms() {
        ClientProgressState state = new ClientProgressState(
                Set.of(), Set.of(new PokemonResearchKey("cobblemon:raichu", "normal")));

        assertTrue(state.hasCaughtForm("cobblemon:raichu", Set.of("normal")));
        assertFalse(state.hasScannedForm("cobblemon:raichu", Set.of("normal")));
    }

    @Test
    void oneScannedFormDoesNotRevealAnotherForm() {
        ClientProgressState state = new ClientProgressState(
                Set.of(new PokemonResearchKey("cobblemon:raichu", "alolan")), Set.of());

        assertTrue(state.hasScannedSpecies("cobblemon:raichu"));
        assertTrue(state.hasScannedForm("cobblemon:raichu", Set.of("alolan")));
        assertFalse(state.hasScannedForm("cobblemon:raichu", Set.of("normal")));
    }
}
