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
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlayerProgressStorageTest {
    @TempDir
    Path temporaryDirectory;

    @Test
    void missingPlayerFileLoadsAsEmptyProgress() throws IOException {
        PlayerProgressStorage storage = new PlayerProgressStorage(temporaryDirectory);

        assertEquals(PlayerPokedexProgress.empty().stateOf(key()),
                storage.load(UUID.randomUUID()).stateOf(key()));
    }

    @Test
    void roundTripPreservesScannedAndCaughtSetsSeparately() throws IOException {
        UUID playerId = UUID.randomUUID();
        PlayerProgressStorage storage = new PlayerProgressStorage(temporaryDirectory);
        PlayerPokedexProgress progress = PlayerPokedexProgress.empty()
                .recordScan(key())
                .recordCaught(new PokemonResearchKey("cobblemon:eevee", "normal"));

        storage.save(playerId, progress);

        PlayerPokedexProgress loaded = storage.load(playerId);
        assertEquals(progress.scannedEntries(), loaded.scannedEntries());
        assertEquals(progress.caughtEntries(), loaded.caughtEntries());
        assertTrue(Files.exists(storage.playerFile(playerId)));
    }

    @Test
    void filesAreSeparatedByPlayerUuid() throws IOException {
        UUID first = UUID.randomUUID();
        UUID second = UUID.randomUUID();
        PlayerProgressStorage storage = new PlayerProgressStorage(temporaryDirectory);

        storage.save(first, PlayerPokedexProgress.empty().recordScan(key()));

        assertTrue(storage.load(first).isScanned(key()));
        assertFalse(storage.load(second).isScanned(key()));
        assertNotEqualsPath(storage.playerFile(first), storage.playerFile(second));
    }

    @Test
    void samePlayerStartsWithIndependentProgressInEachWorld() throws IOException {
        UUID playerId = UUID.randomUUID();
        Path firstWorldRoot = temporaryDirectory.resolve("world-a");
        Path secondWorldRoot = temporaryDirectory.resolve("world-b");
        PlayerProgressStorage firstWorld = new PlayerProgressStorage(firstWorldRoot);
        PlayerProgressStorage secondWorld = new PlayerProgressStorage(secondWorldRoot);

        firstWorld.save(playerId, PlayerPokedexProgress.empty().recordScan(key())
                .recordCaught(new PokemonResearchKey("cobblemon:eevee", "normal")));

        assertTrue(firstWorld.load(playerId).isScanned(key()));
        assertTrue(firstWorld.load(playerId).isCaught(
                new PokemonResearchKey("cobblemon:eevee", "normal")));
        assertEquals(PlayerPokedexProgress.empty().stateOf(key()),
                secondWorld.load(playerId).stateOf(key()));
        assertFalse(Files.exists(secondWorld.playerFile(playerId)));
    }

    @Test
    void unsupportedSchemaIsRejectedWithoutReplacingTheFile() throws IOException {
        UUID playerId = UUID.randomUUID();
        PlayerProgressStorage storage = new PlayerProgressStorage(temporaryDirectory);
        Path file = storage.playerFile(playerId);
        Files.createDirectories(file.getParent());
        String invalid = "{\"schemaVersion\":999,\"playerUuid\":\"" + playerId + "\"}";
        Files.writeString(file, invalid);

        assertThrows(IOException.class, () -> storage.load(playerId));
        assertEquals(invalid, Files.readString(file));
    }

    @Test
    void mismatchedEmbeddedPlayerUuidIsRejected() throws IOException {
        UUID playerId = UUID.randomUUID();
        PlayerProgressStorage storage = new PlayerProgressStorage(temporaryDirectory);
        Path file = storage.playerFile(playerId);
        Files.createDirectories(file.getParent());
        Files.writeString(file, "{\"schemaVersion\":1,\"playerUuid\":\""
                + UUID.randomUUID() + "\",\"scannedEntries\":[],\"caughtEntries\":[]}");

        assertThrows(IOException.class, () -> storage.load(playerId));
    }

    private static PokemonResearchKey key() {
        return new PokemonResearchKey("cobblemon:pikachu", "normal");
    }

    private static void assertNotEqualsPath(Path first, Path second) {
        org.junit.jupiter.api.Assertions.assertNotEquals(first, second);
    }
}
