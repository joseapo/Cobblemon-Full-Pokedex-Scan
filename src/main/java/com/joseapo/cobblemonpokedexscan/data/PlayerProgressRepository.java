package com.joseapo.cobblemonpokedexscan.data;

import java.io.IOException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Server-thread-confined, UUID-keyed cache and dirty tracker for player progress.
 *
 * A UUID's progress is loaded lazily and never shared with another player.
 * Failed writes leave that UUID dirty so a later save can retry it.
 */
public final class PlayerProgressRepository {
    private final PlayerProgressStorage storage;
    private final Map<UUID, PlayerPokedexProgress> loaded = new HashMap<>();
    private final Set<UUID> dirty = new HashSet<>();

    public PlayerProgressRepository(PlayerProgressStorage storage) {
        this.storage = Objects.requireNonNull(storage, "storage");
    }

    public PlayerPokedexProgress get(UUID playerId) throws IOException {
        Objects.requireNonNull(playerId, "playerId");
        PlayerPokedexProgress existing = loaded.get(playerId);
        if (existing != null) {
            return existing;
        }

        PlayerPokedexProgress progress = storage.load(playerId);
        loaded.put(playerId, progress);
        return progress;
    }

    public PlayerPokedexProgress recordScan(UUID playerId, PokemonResearchKey key) throws IOException {
        PlayerPokedexProgress current = get(playerId);
        PlayerPokedexProgress updated = current.recordScan(key);
        updateIfChanged(playerId, current, updated);
        return updated;
    }

    public PlayerPokedexProgress recordCaught(UUID playerId, PokemonResearchKey key) throws IOException {
        PlayerPokedexProgress current = get(playerId);
        PlayerPokedexProgress updated = current.recordCaught(key);
        updateIfChanged(playerId, current, updated);
        return updated;
    }

    public boolean isDirty(UUID playerId) {
        return dirty.contains(Objects.requireNonNull(playerId, "playerId"));
    }

    public Set<UUID> dirtyPlayers() {
        return Set.copyOf(dirty);
    }

    public void save(UUID playerId) throws IOException {
        Objects.requireNonNull(playerId, "playerId");
        if (!dirty.contains(playerId)) {
            return;
        }

        PlayerPokedexProgress progress = loaded.get(playerId);
        if (progress == null) {
            throw new IllegalStateException("Dirty player has no loaded progress: " + playerId);
        }

        // Clear dirty only after a successful durable write.
        storage.save(playerId, progress);
        dirty.remove(playerId);
    }

    public void saveAll() throws IOException {
        IOException failure = null;
        for (UUID playerId : Set.copyOf(dirty)) {
            try {
                save(playerId);
            } catch (IOException exception) {
                if (failure == null) {
                    failure = new IOException("One or more player progress files could not be saved.");
                }
                failure.addSuppressed(exception);
            }
        }
        if (failure != null) {
            throw failure;
        }
    }

    public void unload(UUID playerId) throws IOException {
        Objects.requireNonNull(playerId, "playerId");
        save(playerId);
        loaded.remove(playerId);
    }

    private void updateIfChanged(
            UUID playerId,
            PlayerPokedexProgress previous,
            PlayerPokedexProgress updated
    ) {
        if (previous != updated) {
            loaded.put(playerId, updated);
            dirty.add(playerId);
        }
    }
}
