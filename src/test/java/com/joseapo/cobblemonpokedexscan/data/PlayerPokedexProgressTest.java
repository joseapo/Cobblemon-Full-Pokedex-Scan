package com.joseapo.cobblemonpokedexscan.data;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlayerPokedexProgressTest {
    private static final PokemonResearchKey PIKACHU =
            new PokemonResearchKey("cobblemon:pikachu", "normal");

    @Test
    void newEntryStartsUnknown() {
        PlayerPokedexProgress progress = PlayerPokedexProgress.empty();

        assertEquals(PlayerPokedexProgress.EntryState.UNKNOWN, progress.stateOf(PIKACHU));
        assertFalse(progress.isScanned(PIKACHU));
        assertFalse(progress.isCaught(PIKACHU));
    }

    @Test
    void scanningRevealsEntryWithoutMarkingItCaught() {
        PlayerPokedexProgress progress = PlayerPokedexProgress.empty().recordScan(PIKACHU);

        assertEquals(PlayerPokedexProgress.EntryState.SCANNED, progress.stateOf(PIKACHU));
        assertTrue(progress.isScanned(PIKACHU));
        assertFalse(progress.isCaught(PIKACHU));
    }

    @Test
    void catchingRevealsEntryAndMarksHistoricalCatch() {
        PlayerPokedexProgress progress = PlayerPokedexProgress.empty().recordCaught(PIKACHU);

        assertEquals(PlayerPokedexProgress.EntryState.CAUGHT, progress.stateOf(PIKACHU));
        assertFalse(progress.isScanned(PIKACHU));
        assertTrue(progress.isCaught(PIKACHU));
    }

    @Test
    void scanningAnAlreadyCaughtEntryIsANoOp() {
        PlayerPokedexProgress caught = PlayerPokedexProgress.empty().recordCaught(PIKACHU);

        assertSame(caught, caught.recordScan(PIKACHU));
    }

    @Test
    void catchingAnAlreadyScannedEntryPreservesIndependentScanHistory() {
        PlayerPokedexProgress scanned = PlayerPokedexProgress.empty().recordScan(PIKACHU);
        PlayerPokedexProgress caught = scanned.recordCaught(PIKACHU);

        assertEquals(PlayerPokedexProgress.EntryState.CAUGHT, caught.stateOf(PIKACHU));
        assertTrue(caught.isScanned(PIKACHU));
        assertTrue(caught.isCaught(PIKACHU));
    }

    @Test
    void repeatedOperationsAreIdempotent() {
        PlayerPokedexProgress scanned = PlayerPokedexProgress.empty().recordScan(PIKACHU);
        PlayerPokedexProgress caught = scanned.recordCaught(PIKACHU);

        assertSame(scanned, scanned.recordScan(PIKACHU));
        assertSame(caught, caught.recordCaught(PIKACHU));
    }

    @Test
    void constructorMakesDefensiveImmutableCopies() {
        PlayerPokedexProgress progress = new PlayerPokedexProgress(Set.of(PIKACHU), Set.of());

        org.junit.jupiter.api.Assertions.assertThrows(
                UnsupportedOperationException.class,
                () -> progress.scannedEntries().clear()
        );
    }
}
