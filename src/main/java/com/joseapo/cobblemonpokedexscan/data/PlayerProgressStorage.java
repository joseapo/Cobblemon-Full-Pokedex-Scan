package com.joseapo.cobblemonpokedexscan.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Versioned JSON persistence for one player's independent Pokédex progress.
 *
 * Each UUID owns one file. Writes use a temporary file in the same directory
 * followed by an atomic replace where the filesystem supports it.
 */
public final class PlayerProgressStorage {
    public static final int CURRENT_SCHEMA_VERSION = 1;
    private static final String FILE_SUFFIX = ".json";

    private final Path playersDirectory;

    public PlayerProgressStorage(Path worldDataDirectory) {
        this.playersDirectory = worldDataDirectory
                .resolve("data")
                .resolve("cobblemon_full_pokedex_scan")
                .resolve("players");
    }

    public PlayerPokedexProgress load(UUID playerId) throws IOException {
        Path file = playerFile(playerId);
        if (!Files.exists(file)) {
            return PlayerPokedexProgress.empty();
        }

        try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            JsonElement rootElement = JsonParser.parseReader(reader);
            if (!rootElement.isJsonObject()) {
                throw new IOException("Player progress file root must be a JSON object: " + file);
            }

            JsonObject root = rootElement.getAsJsonObject();
            int schemaVersion = requiredInt(root, "schemaVersion");
            if (schemaVersion != CURRENT_SCHEMA_VERSION) {
                throw new IOException("Unsupported player progress schema version "
                        + schemaVersion + " in " + file);
            }

            UUID storedPlayerId;
            try {
                storedPlayerId = UUID.fromString(requiredString(root, "playerUuid"));
            } catch (IllegalArgumentException exception) {
                throw new IOException("Invalid player UUID in " + file, exception);
            }
            if (!playerId.equals(storedPlayerId)) {
                throw new IOException("Player UUID does not match progress file name: " + file);
            }

            Set<PokemonResearchKey> scanned = readEntries(root, "scannedEntries");
            Set<PokemonResearchKey> caught = readEntries(root, "caughtEntries");
            return new PlayerPokedexProgress(scanned, caught);
        } catch (JsonParseException | IllegalStateException | UnsupportedOperationException exception) {
            throw new IOException("Could not parse player progress file: " + file, exception);
        }
    }

    public void save(UUID playerId, PlayerPokedexProgress progress) throws IOException {
        if (playerId == null || progress == null) {
            throw new IllegalArgumentException("Player ID and progress are required.");
        }

        Files.createDirectories(playersDirectory);
        Path destination = playerFile(playerId);
        Path temporary = Files.createTempFile(playersDirectory, playerId + ".", ".tmp");

        try {
            JsonObject root = new JsonObject();
            root.addProperty("schemaVersion", CURRENT_SCHEMA_VERSION);
            root.addProperty("playerUuid", playerId.toString());
            root.add("scannedEntries", writeEntries(progress.scannedEntries()));
            root.add("caughtEntries", writeEntries(progress.caughtEntries()));

            byte[] bytes = root.toString().getBytes(StandardCharsets.UTF_8);
            try (FileChannel channel = FileChannel.open(
                    temporary,
                    StandardOpenOption.WRITE,
                    StandardOpenOption.TRUNCATE_EXISTING
            )) {
                java.nio.ByteBuffer buffer = java.nio.ByteBuffer.wrap(bytes);
                while (buffer.hasRemaining()) {
                    channel.write(buffer);
                }
                channel.force(true);
            }

            try {
                Files.move(temporary, destination,
                        StandardCopyOption.ATOMIC_MOVE,
                        StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException exception) {
                Files.move(temporary, destination, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    public Path playerFile(UUID playerId) {
        if (playerId == null) {
            throw new IllegalArgumentException("Player ID is required.");
        }
        return playersDirectory.resolve(playerId + FILE_SUFFIX);
    }

    private static JsonArray writeEntries(Set<PokemonResearchKey> entries) {
        JsonArray array = new JsonArray();
        entries.stream()
                .sorted((left, right) -> {
                    int speciesOrder = left.speciesId().compareTo(right.speciesId());
                    return speciesOrder != 0 ? speciesOrder : left.formId().compareTo(right.formId());
                })
                .forEach(key -> {
                    JsonObject entry = new JsonObject();
                    entry.addProperty("speciesId", key.speciesId());
                    entry.addProperty("formId", key.formId());
                    array.add(entry);
                });
        return array;
    }

    private static Set<PokemonResearchKey> readEntries(JsonObject root, String property) throws IOException {
        JsonElement element = root.get(property);
        if (element == null || !element.isJsonArray()) {
            throw new IOException("Missing or invalid '" + property + "' array.");
        }

        Set<PokemonResearchKey> entries = new HashSet<>();
        JsonArray array = element.getAsJsonArray();
        for (JsonElement entryElement : array) {
            if (!entryElement.isJsonObject()) {
                throw new IOException("Invalid entry in '" + property + "'.");
            }
            JsonObject entry = entryElement.getAsJsonObject();
            try {
                entries.add(new PokemonResearchKey(
                        requiredString(entry, "speciesId"),
                        requiredString(entry, "formId")
                ));
            } catch (IllegalArgumentException | NullPointerException exception) {
                throw new IOException("Invalid species/form key in '" + property + "'.", exception);
            }
        }
        return entries;
    }

    private static String requiredString(JsonObject object, String property) throws IOException {
        JsonElement value = object.get(property);
        if (value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString()) {
            throw new IOException("Missing or invalid string property '" + property + "'.");
        }
        String result = value.getAsString();
        if (result.isBlank()) {
            throw new IOException("Property '" + property + "' must not be blank.");
        }
        return result;
    }

    private static int requiredInt(JsonObject object, String property) throws IOException {
        JsonElement value = object.get(property);
        if (value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isNumber()) {
            throw new IOException("Missing or invalid numeric property '" + property + "'.");
        }
        try {
            return value.getAsInt();
        } catch (NumberFormatException exception) {
            throw new IOException("Invalid numeric property '" + property + "'.", exception);
        }
    }
}
