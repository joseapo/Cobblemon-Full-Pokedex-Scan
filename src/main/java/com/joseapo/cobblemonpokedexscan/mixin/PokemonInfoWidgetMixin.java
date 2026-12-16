package com.joseapo.cobblemonpokedexscan.mixin;

import com.cobblemon.mod.common.api.pokedex.AbstractPokedexManager;
import com.cobblemon.mod.common.api.pokedex.PokedexEntryProgress;
import com.cobblemon.mod.common.client.gui.pokedex.PokedexGUI;
import com.cobblemon.mod.common.client.gui.pokedex.widgets.PokemonInfoWidget;
import com.cobblemon.mod.common.api.pokedex.entry.PokedexEntry;
import com.joseapo.cobblemonpokedexscan.client.ClientProgressSnapshot;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Allows the native portrait widget to render the name and model for scanned species
 * without making its caught indicator or caught-only decorations appear.
 */
@Mixin(PokemonInfoWidget.class)
public abstract class PokemonInfoWidgetMixin {
    @Shadow private PokedexEntry currentEntry;
    @Shadow private abstract boolean isSelectedPokemonOwned();
    @Redirect(
            method = "renderWidget",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/cobblemon/mod/common/api/pokedex/AbstractPokedexManager;getKnowledgeForSpecies(Lnet/minecraft/resources/ResourceLocation;)Lcom/cobblemon/mod/common/api/pokedex/PokedexEntryProgress;"
            )
    )
    private PokedexEntryProgress cobblemonFullPokedexScan$showScannedSpeciesName(
            AbstractPokedexManager manager,
            ResourceLocation speciesId
    ) {
        PokedexEntryProgress nativeKnowledge = manager.getKnowledgeForSpecies(speciesId);
        if (Minecraft.getInstance().screen instanceof PokedexGUI
                && nativeKnowledge == PokedexEntryProgress.NONE
                && ClientProgressSnapshot.current().hasScannedSpecies(speciesId.toString())) {
            return PokedexEntryProgress.ENCOUNTERED;
        }
        return nativeKnowledge;
    }
    @Redirect(
            method = "renderWidget",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/cobblemon/mod/common/client/gui/pokedex/widgets/PokemonInfoWidget;isSelectedPokemonOwned()Z",
                    ordinal = 2
            )
    )
    private boolean cobblemonFullPokedexScan$showTypesForScannedSpecies(PokemonInfoWidget widget) {
        if (isSelectedPokemonOwned()) {
            return true;
        }
        return Minecraft.getInstance().screen instanceof PokedexGUI
                && currentEntry != null
                && ClientProgressSnapshot.current().hasScannedSpecies(currentEntry.getSpeciesId().toString());
    }
}
