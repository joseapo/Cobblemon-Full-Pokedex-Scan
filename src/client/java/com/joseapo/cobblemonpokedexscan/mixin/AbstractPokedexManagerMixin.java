package com.joseapo.cobblemonpokedexscan.mixin;

import com.cobblemon.mod.common.api.pokedex.AbstractPokedexManager;
import com.cobblemon.mod.common.api.pokedex.entry.PokedexEntry;
import com.cobblemon.mod.common.api.pokedex.entry.PokedexForm;
import com.cobblemon.mod.common.client.gui.pokedex.PokedexGUI;
import com.joseapo.cobblemonpokedexscan.client.ClientProgressSnapshot;
import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/** Adds scanned forms only to the native Pokédex screen's temporary view. */
@Mixin(AbstractPokedexManager.class)
public abstract class AbstractPokedexManagerMixin {
    @Inject(method = "getEncounteredForms", at = @At("RETURN"), cancellable = true, remap = false)
    private void cobblemonFullPokedexScan$includeScannedEncounteredForms(
            PokedexEntry entry, CallbackInfoReturnable<List<PokedexForm>> cir) {
        if (MinecraftClient.getInstance().currentScreen instanceof PokedexGUI) {
            cir.setReturnValue(ClientProgressSnapshot.includeScannedForms(entry, cir.getReturnValue()));
        }
    }

    @Inject(method = "getCaughtForms", at = @At("RETURN"), cancellable = true, remap = false)
    private void cobblemonFullPokedexScan$includeScannedCaughtForms(
            PokedexEntry entry, CallbackInfoReturnable<List<PokedexForm>> cir) {
        if (MinecraftClient.getInstance().currentScreen instanceof PokedexGUI) {
            cir.setReturnValue(ClientProgressSnapshot.includeScannedForms(entry, cir.getReturnValue()));
        }
    }
}
