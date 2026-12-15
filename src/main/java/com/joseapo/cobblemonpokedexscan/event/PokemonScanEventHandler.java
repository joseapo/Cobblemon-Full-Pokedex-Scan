package com.joseapo.cobblemonpokedexscan.event;

import com.cobblemon.mod.common.api.Priority;
import com.cobblemon.mod.common.api.events.CobblemonEvents;
import com.cobblemon.mod.common.api.events.pokedex.scanning.PokemonScannedEvent;
import com.joseapo.cobblemonpokedexscan.CobblemonFullPokedexScan;

/**
 * Server-side integration point for Cobblemon's completed native Pokédex scans.
 *
 * Progress recording is deliberately not performed here yet. The independent
 * per-player research store and its persistence lifecycle must be implemented
 * and tested before this callback is allowed to mutate player progress.
 */
public final class PokemonScanEventHandler {
    private PokemonScanEventHandler() {
    }

    public static void register() {
        CobblemonEvents.POKEMON_SCANNED.subscribe(Priority.NORMAL, PokemonScanEventHandler::onPokemonScanned);
    }

    private static kotlin.Unit onPokemonScanned(PokemonScannedEvent event) {
        if (event == null || event.getPlayer() == null || event.getPlayer().getServer() == null) {
            return kotlin.Unit.INSTANCE;
        }

        CobblemonFullPokedexScan.LOGGER.debug(
                "Received Cobblemon native Pokédex scan event for player {}",
                event.getPlayer().getUuid()
        );
        return kotlin.Unit.INSTANCE;
    }
}
