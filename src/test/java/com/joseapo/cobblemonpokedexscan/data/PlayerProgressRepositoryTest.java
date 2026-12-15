package com.joseapo.cobblemonpokedexscan.data;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlayerProgressRepositoryTest {
    @TempDir
    Path temporaryDirectory;

    @Test
    void progressIsIsolatedByPlayerUuid() throws IOException {
        PlayerProgressRepository repository = new PlayerProgressRepository(
                new PlayerProgressStorage(temporaryDirectory));
        UUID first = UUID.randomUUID();
        UUID second = UUID.randomUUID();
        PokemonResearchKey pikachu = new PokemonResearchKey("cobblemon:pikachu", "normal");

        repository.recordScan(first, pikachu);

        assertTrue(repository.get(first).isScanned(pikachu));
        assertFalse(repository.get(second).isScanned(pikachu));
        assertTrue(repository.isDirty(first));
        assertFalse(repository.isDirty(second));
    }

    @Test
    void successfulSaveClearsDirtyAndCanBeReloaded() throws IOException {
        PlayerProgressRepository repository = new PlayerProgressRepository(
                new PlayerProgressStorage(temporaryDirectory));
        UUID playerId = UUID.randomUUID();
        PokemonResearchKey pikachu = new PokemonResearchKey("cobblemon:pikachu", "normal");

        repository.recordScan(playerId, pikachu);
        repository.save(playerId);

        assertFalse(repository.isDirty(playerId));
        repository.unload(playerId);
        assertTrue(repository.get(playerId).isScanned(pikachu));
    }

    @Test
    void repeatedScanDoesNotMarkCleanProgressDirtyAgain() throws IOException {
        PlayerProgressRepository repository = new PlayerProgressRepository(
                new PlayerProgressStorage(temporaryDirectory));
        UUID playerId = UUID.randomUUID();
        PokemonResearchKey pikachu = new PokemonResearchKey("cobblemon:pikachu", "normal");

        repository.recordScan(playerId, pikachu);
        repository.save(playerId);
        repository.recordScan(playerId, pikachu);

        assertFalse(repository.isDirty(playerId));
    }

    @Test
    void unloadSavesBeforeDroppingCachedProgress() throws IOException {
        PlayerProgressRepository repository = new PlayerProgressRepository(
                new PlayerProgressStorage(temporaryDirectory));
        UUID playerId = UUID.randomUUID();
        PokemonResearchKey pikachu = new PokemonResearchKey("cobblemon:pikachu", "normal");

        repository.recordCaught(playerId, pikachu);
        repository.unload(playerId);

        assertEquals(PlayerPokedexProgress.EntryState.CAUGHT,
                repository.get(playerId).stateOf(pikachu));
    }
}
