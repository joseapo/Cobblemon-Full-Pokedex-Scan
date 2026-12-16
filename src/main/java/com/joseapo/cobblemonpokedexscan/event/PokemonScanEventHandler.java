package com.joseapo.cobblemonpokedexscan.event;

import com.cobblemon.mod.common.api.Priority;
import com.cobblemon.mod.common.api.events.CobblemonEvents;
import com.cobblemon.mod.common.api.events.pokedex.scanning.PokemonScannedEvent;
import com.joseapo.cobblemonpokedexscan.CobblemonFullPokedexScan;
import com.joseapo.cobblemonpokedexscan.data.PlayerPokedexProgress;
import com.joseapo.cobblemonpokedexscan.data.PlayerProgressService;
import com.joseapo.cobblemonpokedexscan.data.PokemonResearchKey;

import java.io.IOException;

/**
 * Records completed native Pokédex scans in the scanning player's own progress.
 *
 * The event is emitted after Cobblemon has completed its native scan flow.
 * This listener only updates the add-on's independent UUID-keyed data.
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
            // Apparent identity preserves Cobblemon's disguise-aware Pokédex presentation.
            key = PokemonResearchKey.from(event.getScannedPokemonEntityData());
        } catch (IllegalArgumentException | NullPointerException exception) {
            CobblemonFullPokedexScan.LOGGER.warn(
                    "Could not create a stable species/form key for a completed Pokédex scan by player {}",
                    event.getPlayer().getUuid(),
                    exception
            );
            return kotlin.Unit.INSTANCE;
        }

        try {
            var repository = PlayerProgressService.repository(event.getPlayer().getServer());
            PlayerPokedexProgress progress = repository.recordScan(event.getPlayer().getUuid(), key);
            // Persist the completed scan immediately; failed writes stay dirty for autosave retry.
            repository.save(event.getPlayer().getUuid());

            CobblemonFullPokedexScan.LOGGER.debug(
                    "Recorded Pokédex scan {} / {} for player {} (state: {}, owned: {})",
                    key.speciesId(),
                    key.formId(),
                    event.getPlayer().getUuid(),
                    progress.stateOf(key),
                    event.isOwned()
            );
        } catch (IOException exception) {
            CobblemonFullPokedexScan.LOGGER.error(
                    "Could not persist Pokédex scan {} / {} for player {}. The scan remains pending for retry.",
                    key.speciesId(), key.formId(), event.getPlayer().getUuid(), exception);
        } finally {
            // Send the in-memory server state to its owner even when durable save needs retry.
            PlayerProgressService.syncPlayer(event.getPlayer().getServer(), event.getPlayer().getUuid());
        }
        return kotlin.Unit.INSTANCE;
    }
}
