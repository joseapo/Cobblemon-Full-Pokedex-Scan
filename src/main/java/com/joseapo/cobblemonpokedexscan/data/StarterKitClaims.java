package com.joseapo.cobblemonpokedexscan.data;

import java.io.IOException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;
import java.util.UUID;

/** Independent, durable, once-per-player-per-world starter-kit claims. */
public final class StarterKitClaims {
    private final Path directory;

    public StarterKitClaims(Path worldRoot) {
        this.directory = Objects.requireNonNull(worldRoot, "worldRoot")
                .resolve("data").resolve("cobblemon_full_pokedex_scan").resolve("starter_kit_claims");
    }

    public boolean isClaimed(UUID playerId) {
        return Files.exists(file(playerId));
    }

    /** Claim before delivering items. Never grant while storage cannot be written. */
    public boolean claim(UUID playerId) throws IOException {
        Files.createDirectories(directory);
        try {
            Files.createFile(file(playerId));
            return true;
        } catch (FileAlreadyExistsException alreadyClaimed) {
            return false;
        }
    }

    private Path file(UUID playerId) {
        return directory.resolve(Objects.requireNonNull(playerId, "playerId") + ".claimed");
    }
}
