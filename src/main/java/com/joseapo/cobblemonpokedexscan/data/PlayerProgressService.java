package com.joseapo.cobblemonpokedexscan.data;

import com.joseapo.cobblemonpokedexscan.CobblemonFullPokedexScan;
import com.joseapo.cobblemonpokedexscan.network.ProgressSyncNetworking;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.WorldSavePath;

import java.io.IOException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Owns the UUID-keyed progress repository for each running Minecraft server.
 *
 * All callbacks run on the logical server thread. Saves are retried on later
 * autosave ticks when an earlier write fails.
 */
public final class PlayerProgressService {
    private static final int AUTOSAVE_INTERVAL_TICKS = 6_000;

    private static final Map<MinecraftServer, PlayerProgressRepository> REPOSITORIES = new HashMap<>();
    private static final Map<MinecraftServer, Integer> TICKS_UNTIL_AUTOSAVE = new HashMap<>();
    private static final Map<MinecraftServer, Set<UUID>> PENDING_JOIN_SYNC = new HashMap<>();

    private PlayerProgressService() {
    }

    public static void register() {
        ServerLifecycleEvents.SERVER_STARTED.register(PlayerProgressService::onServerStarted);
        ServerLifecycleEvents.SERVER_STOPPING.register(PlayerProgressService::onServerStopping);
        ServerLifecycleEvents.SERVER_STOPPED.register(PlayerProgressService::onServerStopped);
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            UUID playerId = handler.getPlayer().getUuid();
            if (loadPlayer(server, playerId) && !syncPlayer(server, playerId)) {
                // The connection may not have completed custom-payload negotiation yet.
                // Keep retrying on server ticks instead of losing the initial snapshot.
                PENDING_JOIN_SYNC.computeIfAbsent(server, ignored -> new HashSet<>()).add(playerId);
            }
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            Set<UUID> pending = PENDING_JOIN_SYNC.get(server);
            if (pending != null) {
                pending.remove(handler.getPlayer().getUuid());
            }
            unloadPlayer(server, handler.getPlayer().getUuid());
        });
        ServerTickEvents.END_SERVER_TICK.register(PlayerProgressService::onEndServerTick);
    }

    public static PlayerProgressRepository repository(MinecraftServer server) {
        PlayerProgressRepository repository = REPOSITORIES.get(server);
        if (repository == null) {
            throw new IllegalStateException("Player progress repository is not initialized for this server.");
        }
        return repository;
    }

    private static void onServerStarted(MinecraftServer server) {
        PlayerProgressStorage storage = new PlayerProgressStorage(server.getSavePath(WorldSavePath.ROOT));
        REPOSITORIES.put(server, new PlayerProgressRepository(storage));
        TICKS_UNTIL_AUTOSAVE.put(server, AUTOSAVE_INTERVAL_TICKS);
        CobblemonFullPokedexScan.LOGGER.info("Initialized UUID-keyed Pokédex progress storage for world {}",
                server.getSavePath(WorldSavePath.ROOT));
    }

    private static boolean loadPlayer(MinecraftServer server, UUID playerId) {
        try {
            repository(server).get(playerId);
            CobblemonFullPokedexScan.LOGGER.debug("Loaded Pokédex progress for player {}", playerId);
            return true;
        } catch (IOException exception) {
            CobblemonFullPokedexScan.LOGGER.error(
                    "Could not load Pokédex progress for player {}. Existing file was left untouched.",
                    playerId,
                    exception
            );
            return false;
        }
    }

    /** Sends the latest server-authoritative snapshot to this UUID's connected player only. */
    public static boolean syncPlayer(MinecraftServer server, UUID playerId) {
        try {
            return ProgressSyncNetworking.syncIfOnline(server, playerId, repository(server).get(playerId));
        } catch (IOException exception) {
            CobblemonFullPokedexScan.LOGGER.error(
                    "Could not prepare Pokédex progress sync for player {}.", playerId, exception);
            return false;
        }
    }

    private static void unloadPlayer(MinecraftServer server, UUID playerId) {
        try {
            repository(server).unload(playerId);
        } catch (IOException exception) {
            CobblemonFullPokedexScan.LOGGER.error(
                    "Could not save Pokédex progress while disconnecting player {}. It remains pending for retry.",
                    playerId,
                    exception
            );
        }
    }

    private static void onEndServerTick(MinecraftServer server) {
        retryPendingJoinSync(server);
        int remaining = TICKS_UNTIL_AUTOSAVE.getOrDefault(server, AUTOSAVE_INTERVAL_TICKS) - 1;
        if (remaining > 0) {
            TICKS_UNTIL_AUTOSAVE.put(server, remaining);
            return;
        }

        TICKS_UNTIL_AUTOSAVE.put(server, AUTOSAVE_INTERVAL_TICKS);
        try {
            repository(server).saveAll();
        } catch (IOException exception) {
            CobblemonFullPokedexScan.LOGGER.error(
                    "One or more Pokédex progress files could not be autosaved. Dirty records remain pending.",
                    exception
            );
        }
    }

    private static void retryPendingJoinSync(MinecraftServer server) {
        Set<UUID> pending = PENDING_JOIN_SYNC.get(server);
        if (pending == null || pending.isEmpty()) {
            return;
        }

        for (UUID playerId : Set.copyOf(pending)) {
            if (server.getPlayerManager().getPlayer(playerId) == null) {
                pending.remove(playerId);
            } else if (syncPlayer(server, playerId)) {
                pending.remove(playerId);
                CobblemonFullPokedexScan.LOGGER.debug(
                        "Completed initial Pokédex progress sync for player {}", playerId);
            }
        }
    }

    private static void onServerStopping(MinecraftServer server) {
        try {
            repository(server).saveAll();
        } catch (IOException exception) {
            CobblemonFullPokedexScan.LOGGER.error(
                    "One or more Pokédex progress files could not be saved during server shutdown.",
                    exception
            );
        }
    }

    private static void onServerStopped(MinecraftServer server) {
        REPOSITORIES.remove(server);
        TICKS_UNTIL_AUTOSAVE.remove(server);
        PENDING_JOIN_SYNC.remove(server);
    }
}
