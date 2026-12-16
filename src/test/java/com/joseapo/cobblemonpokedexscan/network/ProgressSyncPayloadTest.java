package com.joseapo.cobblemonpokedexscan.network;

import com.joseapo.cobblemonpokedexscan.client.ClientProgressSnapshot;
import com.joseapo.cobblemonpokedexscan.data.PlayerPokedexProgress;
import com.joseapo.cobblemonpokedexscan.data.PokemonResearchKey;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class ProgressSyncPayloadTest {
    @AfterEach
    void clearClientSnapshot() {
        ClientProgressSnapshot.clear();
    }

    @Test
    void payloadPreservesSeparateScannedAndCaughtEntries() {
        PokemonResearchKey scanned = new PokemonResearchKey("cobblemon:raichu", "alolan");
        PokemonResearchKey caught = new PokemonResearchKey("cobblemon:pikachu", "standard");
        PlayerPokedexProgress progress = new PlayerPokedexProgress(Set.of(scanned), Set.of(caught));

        ProgressSyncPayload payload = ProgressSyncPayload.from(progress);

        assertEquals(1, payload.scanned().size());
        assertEquals("cobblemon:raichu", payload.scanned().getFirst().speciesId());
        assertEquals("alolan", payload.scanned().getFirst().formId());
        assertEquals(1, payload.caught().size());
        assertEquals("cobblemon:pikachu", payload.caught().getFirst().speciesId());
    }

    @Test
    void clientSnapshotRevealsScannedAndCaughtButNotUnknownForms() {
        PokemonResearchKey scanned = new PokemonResearchKey("cobblemon:raichu", "alolan");
        PokemonResearchKey caught = new PokemonResearchKey("cobblemon:pikachu", "standard");
        PokemonResearchKey unknown = new PokemonResearchKey("cobblemon:eevee", "standard");

        ClientProgressSnapshot.replace(ProgressSyncPayload.from(
                new PlayerPokedexProgress(Set.of(scanned), Set.of(caught))));

        ClientProgressSnapshot snapshot = ClientProgressSnapshot.current();
        assertTrue(snapshot.canReveal(scanned));
        assertTrue(snapshot.isScanned(scanned));
        assertFalse(snapshot.isCaught(scanned));
        assertTrue(snapshot.canReveal(caught));
        assertTrue(snapshot.isCaught(caught));
        assertFalse(snapshot.canReveal(unknown));
    }

    @Test
    void clientSnapshotIsClearedWhenRequested() {
        PokemonResearchKey scanned = new PokemonResearchKey("cobblemon:raichu", "alolan");
        ClientProgressSnapshot.replace(ProgressSyncPayload.from(
                new PlayerPokedexProgress(Set.of(scanned), Set.of())));

        ClientProgressSnapshot.clear();

        assertFalse(ClientProgressSnapshot.current().canReveal(scanned));
    }
}
