package com.joseapo.cobblemonpokedexscan.mixin;

import com.cobblemon.mod.common.api.storage.player.client.ClientPokedexManager;
import com.cobblemon.mod.common.api.pokedex.PokedexEntryProgress;
import com.cobblemon.mod.common.api.pokedex.entry.PokedexEntry;
import com.cobblemon.mod.common.api.pokedex.entry.PokedexForm;
import com.cobblemon.mod.common.client.CobblemonClient;
import com.cobblemon.mod.common.client.gui.pokedex.widgets.PokemonInfoWidget;
import com.joseapo.cobblemonpokedexscan.client.ClientProgressSnapshot;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Reveals the portrait for scanned species while preserving native caught indicators. */
@Mixin(PokemonInfoWidget.class)
public abstract class PokemonInfoWidgetMixin {
    @Redirect(
            method = "renderWidget",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/cobblemon/mod/common/api/storage/player/client/ClientPokedexManager;getKnowledgeForSpecies(Lnet/minecraft/util/Identifier;)Lcom/cobblemon/mod/common/api/pokedex/PokedexEntryProgress;"
            )
    )
    private PokedexEntryProgress cobblemonFullPokedexScan$showScannedSpeciesName(
            ClientPokedexManager manager, Identifier speciesId) {
        PokedexEntryProgress nativeKnowledge = manager.getKnowledgeForSpecies(speciesId);
        if (nativeKnowledge == PokedexEntryProgress.NONE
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
    private boolean cobblemonFullPokedexScan$showTypesForScannedForm(PokemonInfoWidget widget) {
        PokedexEntry entry = widget.getCurrentEntry();
        if (entry == null) {
            return false;
        }
        boolean nativeCaught = CobblemonClient.INSTANCE.getClientPokedexData()
                .getKnowledgeForSpecies(entry.getSpeciesId()) == PokedexEntryProgress.CAUGHT;
        if (nativeCaught) {
            return true;
        }
        int selectedIndex = widget.getSelectedFormIndex();
        if (selectedIndex < 0 || selectedIndex >= widget.getVisibleForms().size()) {
            return false;
        }
        PokedexForm selectedForm = widget.getVisibleForms().get(selectedIndex);
        ClientProgressSnapshot snapshot = ClientProgressSnapshot.current();
        String speciesId = entry.getSpeciesId().toString();
        return snapshot.hasCaughtForm(speciesId, selectedForm.getUnlockForms())
                || snapshot.hasScannedForm(speciesId, selectedForm.getUnlockForms());
    }
}
