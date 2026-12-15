package com.joseapo.cobblemonpokedexscan.event;

import com.cobblemon.mod.common.api.Priority;
import com.cobblemon.mod.common.api.events.CobblemonEvents;
import com.cobblemon.mod.common.api.events.pokedex.scanning.PokemonScannedEvent;
import com.joseapo.cobblemonpokedexscan.CobblemonFullPokedexScan;
import com.joseapo.cobblemonpokedexscan.data.PokemonResearchKey;

/**
 * Server-side integration point for Cobblemon's completed native Pokédex scans.
 *
 * This handler currently validates and identifies the scanned entry only.
 * It must not write progress until the independent per-player store is ready.
 */
public final class PokemonScanEventHandler {
    private PokemonScanEventHandler() {
    }

    public static void register() {
        CobblemonEvents.POKEMON_SCANNED.subscribe(Priority.NORMAL, PokemonScanEventHandler::onPokemonScanned);
    }

    private static kotlin.Unit onPokemonScanned(PokemonScannedEvent event) {
        if (event == null || event.getPlayer() == null || event.getPlayer().getServer() == null
                || event.getScannedPokemonEntityData() == null) {
            return kotlin.Unit.INSTANCE;
        }

        final PokemonResearchKey key;
        try {
            key = PokemonResearchKey.from(event.getScannedPokemonEntityData());
        } catch (IllegalArgumentException | NullPointerException exception) {
            CobblemonFullPokedexScan.LOGGER.warn(
                    "Could not create a stable species/form key for a completed Pokédex scan by player {}",
                    event.getPlayer().getUuid(),
                    exception
            );
            return kotlin.Unit.INSTANCE;
        }

        CobblemonFullPokedexScan.LOGGER.debug(
                "Cobblemon scan identified {} / {} for player {} (owned: {})",
                key.speciesId(),
                key.formId(),
                event.getPlayer().getUuid(),
                event.isOwned()
        );
        return kotlin.Unit.INSTANCE;
    }
}
