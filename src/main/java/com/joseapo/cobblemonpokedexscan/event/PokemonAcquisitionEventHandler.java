package com.joseapo.cobblemonpokedexscan.event;

import com.cobblemon.mod.common.api.Priority;
import com.cobblemon.mod.common.api.events.CobblemonEvents;
import com.cobblemon.mod.common.api.events.pokemon.PokemonCapturedEvent;
import com.cobblemon.mod.common.api.events.pokemon.TradeEvent;
import com.cobblemon.mod.common.pokemon.Pokemon;
import com.cobblemon.mod.common.trade.PlayerTradeParticipant;
import com.cobblemon.mod.common.trade.TradeParticipant;
import com.joseapo.cobblemonpokedexscan.CobblemonFullPokedexScan;
import com.joseapo.cobblemonpokedexscan.data.PlayerPokedexProgress;
import com.joseapo.cobblemonpokedexscan.data.PlayerProgressRepository;
import com.joseapo.cobblemonpokedexscan.data.PlayerProgressService;
import com.joseapo.cobblemonpokedexscan.data.PokemonResearchKey;
import net.minecraft.server.MinecraftServer;

import java.io.IOException;
import java.util.UUID;

/**
 * Records historical catches from successful captures and native player-to-player trades.
 *
 * Trade progress is applied only from TradeEvent.Post. Cobblemon's Post payload
 * associates each participant with the Pokémon that participant receives.
 */
public final class PokemonAcquisitionEventHandler {
    private PokemonAcquisitionEventHandler() {
    }

    public static void register() {
        CobblemonEvents.POKEMON_CAPTURED.subscribe(
                Priority.NORMAL,
                PokemonAcquisitionEventHandler::onPokemonCaptured
        );
        CobblemonEvents.TRADE_EVENT_POST.subscribe(
                Priority.NORMAL,
                PokemonAcquisitionEventHandler::onTradeCompleted
        );
    }

    private static kotlin.Unit onPokemonCaptured(PokemonCapturedEvent event) {
        if (event == null || event.getPlayer() == null || event.getPokemon() == null
                || event.getPlayer().getServer() == null) {
            return kotlin.Unit.INSTANCE;
        }

        recordCaught(
                event.getPlayer().getServer(),
                event.getPlayer().getUuid(),
                event.getPokemon(),
                "capture"
        );
        return kotlin.Unit.INSTANCE;
    }

    private static kotlin.Unit onTradeCompleted(TradeEvent.Post event) {
        if (event == null) {
            return kotlin.Unit.INSTANCE;
        }

        // In Cobblemon 1.7.3, each Post participantPokemon field is the Pokémon
        // received by that participant (TradeManager.performTrade swaps them
        // before constructing TradeEvent.Post). Do not reverse these associations.
        recordTradeReceipt(event.getTradeParticipant1(), event.getTradeParticipant1Pokemon());
        recordTradeReceipt(event.getTradeParticipant2(), event.getTradeParticipant2Pokemon());
        return kotlin.Unit.INSTANCE;
    }

    private static void recordTradeReceipt(TradeParticipant participant, Pokemon receivedPokemon) {
        // Ignore DummyTradeParticipant and any non-player trade implementation.
        if (!(participant instanceof PlayerTradeParticipant playerParticipant) || receivedPokemon == null) {
            return;
        }

        var player = playerParticipant.getPlayer();
        if (player == null || player.getServer() == null
                || !player.getUuid().equals(playerParticipant.getUuid())) {
            return;
        }

        recordCaught(
                player.getServer(),
                player.getUuid(),
                receivedPokemon,
                "player trade"
        );
    }

    private static void recordCaught(
            MinecraftServer server,
            UUID playerId,
            Pokemon pokemon,
            String source
    ) {
        final PokemonResearchKey key;
        try {
            // Captures and trades use the actual species/form, not a scan disguise.
            key = PokemonResearchKey.from(pokemon);
        } catch (IllegalArgumentException | NullPointerException exception) {
            CobblemonFullPokedexScan.LOGGER.warn(
                    "Could not create a stable species/form key for {} by player {}",
                    source,
                    playerId,
                    exception
            );
            return;
        }

        try {
            PlayerProgressRepository repository = PlayerProgressService.repository(server);
            PlayerPokedexProgress progress = repository.recordCaught(playerId, key);
            // Persist immediately; if the write fails, the repository keeps this UUID dirty.
            repository.save(playerId);

            CobblemonFullPokedexScan.LOGGER.debug(
                    "Recorded caught entry {} / {} for player {} (source: {}, state: {})",
                    key.speciesId(),
                    key.formId(),
                    playerId,
                    source,
                    progress.stateOf(key)
            );
        } catch (IOException exception) {
            CobblemonFullPokedexScan.LOGGER.error(
                    "Could not persist caught entry {} / {} for player {} (source: {}). It remains pending for retry.",
                    key.speciesId(),
                    key.formId(),
                    playerId,
                    source,
                    exception
            );
        }
    }
}
