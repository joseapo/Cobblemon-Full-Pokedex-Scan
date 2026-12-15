package com.joseapo.cobblemonpokedexscan;

import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Common entrypoint for Cobblemon Full Pokedex Scan.
 *
 * The first milestone intentionally contains no gameplay hooks. Integration
 * will be added only after the target Cobblemon APIs and lifecycle are verified.
 */
public final class CobblemonFullPokedexScan implements ModInitializer {
    public static final String MOD_ID = "cobblemon_full_pokedex_scan";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        LOGGER.info("Cobblemon Full Pokedex Scan foundation initialized.");
    }
}
