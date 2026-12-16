package com.joseapo.cobblemonpokedexscan.client;

import com.joseapo.cobblemonpokedexscan.data.PlayerPokedexProgress;
import com.joseapo.cobblemonpokedexscan.data.PokemonResearchKey;
import com.joseapo.cobblemonpokedexscan.network.ProgressSyncPayload;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class ClientProgressSnapshotTest {
    @AfterEach
    void clearSnapshot() {
        ClientProgressSnapshot.clear();
    }

    @Test
    void scannedFormIsRecognizedWithoutMarkingItCaught() {
        ClientProgressSnapshot.replace(ProgressSyncPayload.from(
                new PlayerPokedexProgress(
                        Set.of(new PokemonResearchKey("cobblemon:raichu", "alolan")),
                        Set.of())));

        ClientProgressSnapshot snapshot = ClientProgressSnapshot.current();
        assertTrue(snapshot.hasScannedForm("cobblemon:raichu", Set.of("alolan")));
        assertFalse(snapshot.hasScannedForm("cobblemon:raichu", Set.of("normal")));
        assertFalse(snapshot.hasCaughtForm("cobblemon:raichu", Set.of("alolan")));
    }

    @Test
    void unknownFormIsNotRecognized() {
        ClientProgressSnapshot.replace(ProgressSyncPayload.from(PlayerPokedexProgress.empty()));

        ClientProgressSnapshot snapshot = ClientProgressSnapshot.current();
        assertFalse(snapshot.hasScannedForm("cobblemon:raichu", Set.of("alolan")));
        assertFalse(snapshot.hasCaughtForm("cobblemon:raichu", Set.of("alolan")));
    }

    @Test
    void caughtFormIsRecognizedIndependentlyFromScannedForms() {
        ClientProgressSnapshot.replace(ProgressSyncPayload.from(
                new PlayerPokedexProgress(
                        Set.of(),
                        Set.of(new PokemonResearchKey("cobblemon:raichu", "normal")))));

        ClientProgressSnapshot snapshot = ClientProgressSnapshot.current();
        assertTrue(snapshot.hasCaughtForm("cobblemon:raichu", Set.of("normal")));
        assertFalse(snapshot.hasScannedForm("cobblemon:raichu", Set.of("normal")));
    }
}
