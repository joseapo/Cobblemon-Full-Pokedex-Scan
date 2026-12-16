package com.joseapo.cobblemonpokedexscan.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class StarterKitConfigTest {
    @TempDir Path temp;

    @Test
    void freshInstallCreatesDefaultFullKit() throws Exception {
        Path file = temp.resolve("config").resolve(StarterKitConfig.FILE_NAME);
        assertEquals(new StarterKitConfig(true, true, 5, 5), StarterKitConfig.load(file));
        assertTrue(Files.isRegularFile(file));
        assertTrue(StarterKitConfig.load(file).hasReward());
    }

    @Test
    void questBasedPackCanDisableOnlyThePokedex() throws Exception {
        Path file = temp.resolve(StarterKitConfig.FILE_NAME);
        String edited = "enabled=true\ngivePokedex=false\npokeBalls=5\nbread=5\n";
        Files.writeString(file, edited);
        StarterKitConfig config = StarterKitConfig.load(file);
        assertEquals(new StarterKitConfig(true, false, 5, 5), config);
        assertTrue(config.hasReward());
        assertEquals(edited, Files.readString(file));
    }

    @Test
    void supportsIndividualCountsAndCompleteOptOut() throws Exception {
        Path file = temp.resolve(StarterKitConfig.FILE_NAME);
        Files.writeString(file, "enabled=false\ngivePokedex=true\npokeBalls=10\nbread=0\n");
        assertFalse(StarterKitConfig.load(file).hasReward());
        Files.writeString(file, "enabled=true\ngivePokedex=false\npokeBalls=0\nbread=0\n");
        assertFalse(StarterKitConfig.load(file).hasReward());
    }

    @Test
    void invalidValuesFailInsteadOfReturningUnexpectedRewards() throws Exception {
        Path file = temp.resolve(StarterKitConfig.FILE_NAME);
        Files.writeString(file, "givePokedex=maybe\n");
        assertThrows(IllegalArgumentException.class, () -> StarterKitConfig.load(file));
        Files.writeString(file, "pokeBalls=-1\n");
        assertThrows(IllegalArgumentException.class, () -> StarterKitConfig.load(file));
        Files.writeString(file, "bread=65\n");
        assertThrows(IllegalArgumentException.class, () -> StarterKitConfig.load(file));
    }
}
