package com.joseapo.cobblemonpokedexscan.network;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;

import java.util.UUID;

/** Registers the server-to-client progress payload and sends it only to its owner. */
public final class ProgressSyncNetworking {
    private ProgressSyncNetworking() {
    }

    public static void register() {
        PayloadTypeRegistry.playS2C().register(ProgressSyncPayload.ID, ProgressSyncPayload.CODEC);
    }

    public static boolean syncIfOnline(MinecraftServer server, UUID playerId,
                                       com.joseapo.cobblemonpokedexscan.data.PlayerPokedexProgress progress) {
        ServerPlayerEntity player = server.getPlayerManager().getPlayer(playerId);
        if (player == null || !ServerPlayNetworking.canSend(player, ProgressSyncPayload.ID)) {
            return false;
        }
        ServerPlayNetworking.send(player, ProgressSyncPayload.from(progress));
        return true;
    }
}
