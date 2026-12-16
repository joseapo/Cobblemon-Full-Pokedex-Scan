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

    @Test
    void groupedDisplayFormCanBeUnlockedByAnActualFormWithoutMergingProgress() {
        // Cobblemon may expose one display form whose unlockForms include
        // both the ordinary form and a hidden actual form.
        Set<String> groupedUnlockForms = Set.of("normal", "venom");
        ClientProgressState state = new ClientProgressState(
                Set.of(new PokemonResearchKey("cobblemon:arbok", "venom")), Set.of());

        assertTrue(state.hasScannedForm("cobblemon:arbok", groupedUnlockForms));
        assertFalse(state.hasScannedForm("cobblemon:arbok", Set.of("normal")));
        assertFalse(state.hasScannedForm("cobblemon:arbok", Set.of("other")));

        // Visibility of a shared display entry must not synthesize progress
        // for the other actual forms represented by that entry.
        assertEquals(Set.of(new PokemonResearchKey("cobblemon:arbok", "venom")),
                state.scannedEntries());
        assertTrue(state.caughtEntries().isEmpty());
    }

    @Test
    void groupedDisplayFormUnlockedByCaptureRemainsCaughtOnly() {
        Set<String> groupedUnlockForms = Set.of("normal", "venom");
        ClientProgressState state = new ClientProgressState(
                Set.of(), Set.of(new PokemonResearchKey("cobblemon:arbok", "venom")));

        assertTrue(state.hasCaughtForm("cobblemon:arbok", groupedUnlockForms));
        assertFalse(state.hasCaughtForm("cobblemon:arbok", Set.of("normal")));
        assertFalse(state.hasScannedForm("cobblemon:arbok", groupedUnlockForms));
        assertEquals(Set.of(new PokemonResearchKey("cobblemon:arbok", "venom")),
                state.caughtEntries());
        assertTrue(state.scannedEntries().isEmpty());
    }
}
