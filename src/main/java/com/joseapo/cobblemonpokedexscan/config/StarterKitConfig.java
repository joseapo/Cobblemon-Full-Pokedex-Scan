package com.joseapo.cobblemonpokedexscan.config;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Properties;

/** Server-owner settings for the optional starter reward; no dependency on other mods. */
public record StarterKitConfig(boolean enabled, boolean givePokedex, int pokeBalls, int bread) {
    public static final String FILE_NAME = "cobblemon_full_pokedex_scan-starter-kit.properties";

    private static final String DEFAULT_FILE = """
            # Cobblemon Full Pokedex Scan - starter kit / paquete inicial
            # Edit with the game/server closed. Restart to apply these settings.
            # false disables the entire kit.
            enabled=true
            # Set false when a quest or another mod gives the player a Pokedex.
            givePokedex=true
            # Each quantity must be between 0 and 64; 0 disables that item.
            pokeBalls=5
            bread=5
            """;

    public StarterKitConfig {
        if (pokeBalls < 0 || pokeBalls > 64 || bread < 0 || bread > 64) {
            throw new IllegalArgumentException("Starter item counts must be between 0 and 64.");
        }
    }

    public boolean hasReward() {
        return enabled && (givePokedex || pokeBalls > 0 || bread > 0);
    }

    public static StarterKitConfig load(Path file) throws IOException {
        if (Files.notExists(file)) {
            Files.createDirectories(file.toAbsolutePath().getParent());
            Files.writeString(file, DEFAULT_FILE, StandardCharsets.UTF_8, StandardOpenOption.CREATE_NEW);
        }

        Properties properties = new Properties();
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            properties.load(reader);
        }
        return new StarterKitConfig(
                readBoolean(properties, "enabled", true),
                readBoolean(properties, "givePokedex", true),
                readCount(properties, "pokeBalls", 5),
                readCount(properties, "bread", 5)
        );
    }

    private static boolean readBoolean(Properties properties, String key, boolean fallback) {
        String value = properties.getProperty(key, Boolean.toString(fallback)).trim();
        if ("true".equalsIgnoreCase(value)) return true;
        if ("false".equalsIgnoreCase(value)) return false;
        throw new IllegalArgumentException(key + " must be true or false.");
    }

    private static int readCount(Properties properties, String key, int fallback) {
        String value = properties.getProperty(key, Integer.toString(fallback)).trim();
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException(key + " must be a whole number.", exception);
        }
    }
}
