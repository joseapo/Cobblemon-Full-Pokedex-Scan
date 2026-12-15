package com.joseapo.cobblemonpokedexscan;

import com.joseapo.cobblemonpokedexscan.data.PlayerProgressService;
import com.joseapo.cobblemonpokedexscan.event.PokemonScanEventHandler;
import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Common entrypoint for Cobblemon Full Pokedex Scan.
 */
public final class CobblemonFullPokedexScan implements ModInitializer {
    public static final String MOD_ID = "cobblemon_full_pokedex_scan";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        PlayerProgressService.register();
        PokemonScanEventHandler.register();
        LOGGER.info("Cobblemon Full Pokedex Scan foundation initialized.");
    }
}
