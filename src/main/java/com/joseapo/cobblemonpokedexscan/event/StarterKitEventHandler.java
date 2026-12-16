package com.joseapo.cobblemonpokedexscan.event;

import com.cobblemon.mod.common.Cobblemon;
import com.cobblemon.mod.common.CobblemonItems;
import com.cobblemon.mod.common.api.Priority;
import com.cobblemon.mod.common.api.events.CobblemonEvents;
import com.cobblemon.mod.common.api.events.starter.StarterChosenEvent;
import com.cobblemon.mod.common.item.PokedexItem;
import com.joseapo.cobblemonpokedexscan.CobblemonFullPokedexScan;
import com.joseapo.cobblemonpokedexscan.data.StarterKitClaims;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.WorldSavePath;

import java.io.IOException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Delivers a small starter kit only after Cobblemon has accepted a native
 * starter selection. This is a server-side event; clients cannot request a kit.
 */
public final class StarterKitEventHandler {
    private static final int POKE_BALLS = 5;
    private static final int BREAD = 5;
    private static final Map<MinecraftServer, Set<UUID>> PENDING = new HashMap<>();

    private StarterKitEventHandler() {}

    public static void register() {
        CobblemonEvents.STARTER_CHOSEN.subscribe(Priority.LOWEST, StarterKitEventHandler::onStarterChosen);
        ServerTickEvents.END_SERVER_TICK.register(StarterKitEventHandler::completePending);
        ServerLifecycleEvents.SERVER_STOPPING.register(StarterKitEventHandler::completePending);
        ServerLifecycleEvents.SERVER_STOPPED.register(PENDING::remove);
    }

    private static kotlin.Unit onStarterChosen(StarterChosenEvent event) {
        if (event != null && event.getPlayer() != null && event.getPlayer().getServer() != null) {
            // STARTER_CHOSEN is cancellable and runs before Cobblemon adds the
            // selected Pokémon. Defer until its authoritative completion flag is set.
            MinecraftServer server = event.getPlayer().getServer();
            PENDING.computeIfAbsent(server, ignored -> new HashSet<>()).add(event.getPlayer().getUuid());
        }
        return kotlin.Unit.INSTANCE;
    }

    private static void completePending(MinecraftServer server) {
        Set<UUID> pending = PENDING.get(server);
        if (pending == null || pending.isEmpty()) return;

        StarterKitClaims claims = new StarterKitClaims(server.getSavePath(WorldSavePath.ROOT));
        for (UUID playerId : Set.copyOf(pending)) {
            ServerPlayerEntity player = server.getPlayerManager().getPlayer(playerId);
            if (player == null) continue;
            if (!Cobblemon.INSTANCE.getPlayerDataManager().getGenericData(player).getStarterSelected()) {
                // Another listener may have cancelled the selection. A later
                // successful choice will generate its own event.
                pending.remove(playerId);
                continue;
            }
            try {
                if (claims.claim(playerId)) {
                    giveKit(player);
                    CobblemonFullPokedexScan.LOGGER.info("Delivered starter kit to player {}", playerId);
                }
                pending.remove(playerId);
            } catch (IOException exception) {
                // No items were delivered when the claim could not be saved.
                // Do not log every tick or attempt a second unsafe grant.
                pending.remove(playerId);
                CobblemonFullPokedexScan.LOGGER.error(
                        "Could not record the starter kit claim for player {}; no kit was granted", playerId, exception);
            }
        }
        if (pending.isEmpty()) PENDING.remove(server);
    }

    private static void giveKit(ServerPlayerEntity player) {
        boolean hasPokedex = false;
        for (int slot = 0; slot < player.getInventory().size(); slot++) {
            if (player.getInventory().getStack(slot).getItem() instanceof PokedexItem) {
                hasPokedex = true;
                break;
            }
        }
        if (!hasPokedex) {
            player.getInventory().offerOrDrop(new ItemStack(CobblemonItems.POKEDEX_RED));
        }
        player.getInventory().offerOrDrop(new ItemStack(CobblemonItems.POKE_BALL, POKE_BALLS));
        player.getInventory().offerOrDrop(new ItemStack(Items.BREAD, BREAD));
        player.sendMessage(net.minecraft.text.Text.translatable(
                "message.cobblemon_full_pokedex_scan.starter_kit_received"), false);
    }
}
