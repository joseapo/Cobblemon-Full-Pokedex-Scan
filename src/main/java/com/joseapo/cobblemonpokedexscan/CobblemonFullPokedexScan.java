package com.joseapo.cobblemonpokedexscan;

import com.joseapo.cobblemonpokedexscan.data.PlayerProgressService;
import com.joseapo.cobblemonpokedexscan.event.PokemonScanEventHandler;
import com.joseapo.cobblemonpokedexscan.event.StarterKitEventHandler;
import com.joseapo.cobblemonpokedexscan.event.PokemonAcquisitionEventHandler;
import com.joseapo.cobblemonpokedexscan.network.ProgressSyncNetworking;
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
        ProgressSyncNetworking.register();
        PlayerProgressService.register();
        PokemonScanEventHandler.register();
        PokemonAcquisitionEventHandler.register();
        StarterKitEventHandler.register();
        LOGGER.info("Cobblemon Full Pokedex Scan foundation initialized.");
    }
}
