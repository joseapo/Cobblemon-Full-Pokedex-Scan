package com.joseapo.cobblemonpokedexscan.client;

import com.joseapo.cobblemonpokedexscan.network.ProgressSyncPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;

/** Client-only receiver for the server-authoritative progress snapshot. */
public final class CobblemonFullPokedexScanClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(ProgressSyncPayload.ID, (payload, context) ->
                context.client().execute(() -> ClientProgressSnapshot.replace(payload)));

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ClientProgressSnapshot.clear());
    }
}
