package com.joseapo.cobblemonpokedexscan.data;

import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

/**
 * Immutable progress for one player.
 *
 * Scanned knowledge and historical catches are stored independently. A catch
 * reveals the entry without erasing how it was discovered, and a scan never
 * downgrades or changes an existing caught entry.
 */
public final class PlayerPokedexProgress {
    public enum EntryState {
        UNKNOWN,
        SCANNED,
        CAUGHT
    }

    private final Set<PokemonResearchKey> scannedEntries;
    private final Set<PokemonResearchKey> caughtEntries;

    public PlayerPokedexProgress(
            Set<PokemonResearchKey> scannedEntries,
            Set<PokemonResearchKey> caughtEntries
    ) {
        this.scannedEntries = Set.copyOf(Objects.requireNonNull(scannedEntries, "scannedEntries"));
        this.caughtEntries = Set.copyOf(Objects.requireNonNull(caughtEntries, "caughtEntries"));
    }

    public static PlayerPokedexProgress empty() {
        return new PlayerPokedexProgress(Set.of(), Set.of());
    }

    public Set<PokemonResearchKey> scannedEntries() {
        return scannedEntries;
    }

    public Set<PokemonResearchKey> caughtEntries() {
        return caughtEntries;
    }

    public boolean isScanned(PokemonResearchKey key) {
        return scannedEntries.contains(Objects.requireNonNull(key, "key"));
    }

    public boolean isCaught(PokemonResearchKey key) {
        return caughtEntries.contains(Objects.requireNonNull(key, "key"));
    }

    public EntryState stateOf(PokemonResearchKey key) {
        Objects.requireNonNull(key, "key");
        if (caughtEntries.contains(key)) {
            return EntryState.CAUGHT;
        }
        if (scannedEntries.contains(key)) {
            return EntryState.SCANNED;
        }
        return EntryState.UNKNOWN;
    }

    /**
     * Records scan knowledge only when this exact entry is not already caught.
     * Repeated scans are idempotent.
     */
    public PlayerPokedexProgress recordScan(PokemonResearchKey key) {
        Objects.requireNonNull(key, "key");
        if (caughtEntries.contains(key) || scannedEntries.contains(key)) {
            return this;
        }

        Set<PokemonResearchKey> updated = new HashSet<>(scannedEntries);
        updated.add(key);
        return new PlayerPokedexProgress(updated, caughtEntries);
    }

    /**
     * Records a historical catch/received trade. It never removes scan history.
     */
    public PlayerPokedexProgress recordCaught(PokemonResearchKey key) {
        Objects.requireNonNull(key, "key");
        if (caughtEntries.contains(key)) {
            return this;
        }

        Set<PokemonResearchKey> updated = new HashSet<>(caughtEntries);
        updated.add(key);
        return new PlayerPokedexProgress(scannedEntries, updated);
    }
}
