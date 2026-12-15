package com.joseapo.cobblemonpokedexscan.data;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertSame;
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

    @Test
    void failedSaveKeepsProgressDirtyAndCanBeRetried() throws IOException {
        PlayerProgressStorage storage = new PlayerProgressStorage(temporaryDirectory);
        PlayerProgressRepository repository = new PlayerProgressRepository(storage);
        UUID playerId = UUID.randomUUID();
        PokemonResearchKey pikachu = new PokemonResearchKey("cobblemon:pikachu", "normal");

        repository.recordScan(playerId, pikachu);

        // Block creation of the players directory to force the first durable write to fail.
        Path playersDirectory = temporaryDirectory.resolve("data")
                .resolve("cobblemon_full_pokedex_scan")
                .resolve("players");
        Files.createDirectories(playersDirectory.getParent());
        Files.writeString(playersDirectory, "temporary obstruction");

        assertThrows(IOException.class, () -> repository.save(playerId));
        assertTrue(repository.isDirty(playerId));
        assertTrue(repository.get(playerId).isScanned(pikachu));

        Files.delete(playersDirectory);
        repository.save(playerId);

        assertFalse(repository.isDirty(playerId));
        assertTrue(storage.load(playerId).isScanned(pikachu));
    }


    @Test
    void sameSpeciesFormsKeepIndependentProgress() throws IOException {
        PlayerProgressRepository repository = new PlayerProgressRepository(
                new PlayerProgressStorage(temporaryDirectory));
        UUID playerId = UUID.randomUUID();
        PokemonResearchKey baseForm = new PokemonResearchKey("cobblemon:raichu", "normal");
        PokemonResearchKey alolanForm = new PokemonResearchKey("cobblemon:raichu", "alola");

        repository.recordScan(playerId, baseForm);
        repository.recordCaught(playerId, alolanForm);
        repository.save(playerId);

        assertEquals(PlayerPokedexProgress.EntryState.SCANNED,
                repository.get(playerId).stateOf(baseForm));
        assertEquals(PlayerPokedexProgress.EntryState.CAUGHT,
                repository.get(playerId).stateOf(alolanForm));

        repository.unload(playerId);

        assertEquals(PlayerPokedexProgress.EntryState.SCANNED,
                repository.get(playerId).stateOf(baseForm));
        assertEquals(PlayerPokedexProgress.EntryState.CAUGHT,
                repository.get(playerId).stateOf(alolanForm));
    }

    @Test
    void savingOnePlayersProgressDoesNotLeakIntoAnotherPlayersFile() throws IOException {
        PlayerProgressRepository repository = new PlayerProgressRepository(
                new PlayerProgressStorage(temporaryDirectory));
        UUID first = UUID.randomUUID();
        UUID second = UUID.randomUUID();
        PokemonResearchKey pikachu = new PokemonResearchKey("cobblemon:pikachu", "normal");

        repository.recordCaught(first, pikachu);
        repository.save(first);
        repository.unload(first);

        assertTrue(repository.get(first).isCaught(pikachu));
        assertFalse(repository.get(second).isCaught(pikachu));
        assertFalse(Files.exists(temporaryDirectory.resolve("data")
                .resolve("cobblemon_full_pokedex_scan")
                .resolve("players")
                .resolve(second + ".json")));
    }


    @Test
    void scanningThenCatchingSameFormPreservesBothHistoriesAfterReload() throws IOException {
        PlayerProgressRepository repository = new PlayerProgressRepository(
                new PlayerProgressStorage(temporaryDirectory));
        UUID playerId = UUID.randomUUID();
        PokemonResearchKey pikachu = new PokemonResearchKey("cobblemon:pikachu", "normal");

        repository.recordScan(playerId, pikachu);
        repository.save(playerId);
        repository.recordCaught(playerId, pikachu);
        repository.save(playerId);
        repository.unload(playerId);

        PlayerPokedexProgress reloaded = repository.get(playerId);
        assertEquals(PlayerPokedexProgress.EntryState.CAUGHT, reloaded.stateOf(pikachu));
        assertTrue(reloaded.isScanned(pikachu));
        assertTrue(reloaded.isCaught(pikachu));
    }

}
