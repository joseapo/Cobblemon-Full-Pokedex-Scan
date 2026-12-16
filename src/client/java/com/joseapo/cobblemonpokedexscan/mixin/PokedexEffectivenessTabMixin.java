package com.joseapo.cobblemonpokedexscan.mixin;

import com.cobblemon.mod.common.api.pokedex.entry.PokedexEntry;
import com.cobblemon.mod.common.api.pokedex.entry.PokedexForm;
import com.cobblemon.mod.common.api.pokemon.PokemonSpecies;
import com.cobblemon.mod.common.client.gui.pokedex.PokedexGUI;
import com.cobblemon.mod.common.client.gui.pokedex.ScaledButton;
import com.cobblemon.mod.common.pokemon.FormData;
import com.cobblemon.mod.common.pokemon.Species;
import com.joseapo.cobblemonpokedexscan.client.gui.EffectivenessWidget;
import com.joseapo.cobblemonpokedexscan.type.PokemonTypeAdapter;
import net.minecraft.client.gui.GuiEventListener;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/** Adds one independent effectiveness tab after every tab supplied by Cobblemon. */
@Mixin(value = PokedexGUI.class, remap = false)
public abstract class PokedexEffectivenessTabMixin {
    @Shadow @Final private List<ScaledButton> tabButtons;
    @Shadow private PokedexEntry selectedEntry;
    @Shadow private PokedexForm selectedForm;
    @Shadow public int tabInfoIndex;
    @Shadow public GuiEventListener tabInfoElement;

    @Shadow public abstract boolean canSelectTab(int tabIndex);
    @Shadow public abstract void displaytabInfoElement(int tabIndex, boolean update);

    @Unique private int cobblemonFullPokedexScan$effectivenessTabIndex = -1;

    @Inject(method = "setUpTabs", at = @At("TAIL"))
    private void cobblemonFullPokedexScan$addEffectivenessTab(CallbackInfo ci) {
        int nativeTabCount = tabButtons.size();
        cobblemonFullPokedexScan$effectivenessTabIndex = nativeTabCount;
        Screen screen = (Screen) (Object) this;
        float x = (screen.width - 345) / 2.0F;
        float y = (screen.height - 207) / 2.0F;

        // If the installed build has six native tabs, compress the row to the
        // six/seven-tab spacing already considered in Cobblemon's source.
        float step = nativeTabCount >= 6 ? 22.0F : 25.0F;
        float start = nativeTabCount >= 6 ? x + 190.5F : x + 197.0F;
        if (nativeTabCount >= 6) {
            for (int i = 0; i < nativeTabCount; i++) {
                tabButtons.get(i).buttonX = start + (i * step);
            }
        }
        float buttonX = start + (nativeTabCount * step);

        ScaledButton button = new ScaledButton(
                buttonX, y + 181.5F, 16, 16,
                Identifier.of("cobblemon_full_pokedex_scan", "textures/gui/pokedex/effectiveness_tab.png"),
                0.5F, false,
                pressed -> {
                    if (canSelectTab(cobblemonFullPokedexScan$effectivenessTabIndex)) {
                        displaytabInfoElement(cobblemonFullPokedexScan$effectivenessTabIndex, true);
                    }
                }
        );
        tabButtons.add(button);
        screen.addDrawableChild(button);
    }

    @Inject(method = "displaytabInfoElement", at = @At("HEAD"), cancellable = true)
    private void cobblemonFullPokedexScan$displayEffectivenessTab(
            int tabIndex, boolean update, CallbackInfo ci) {
        if (tabIndex != cobblemonFullPokedexScan$effectivenessTabIndex
                || cobblemonFullPokedexScan$effectivenessTabIndex < 0) return;

        // Reuse Cobblemon's normal cleanup for the previously selected panel.
        displaytabInfoElement(0, false);
        Screen screen = (Screen) (Object) this;
        if (tabInfoElement != null) screen.remove(tabInfoElement);

        tabInfoIndex = cobblemonFullPokedexScan$effectivenessTabIndex;
        EffectivenessWidget widget = new EffectivenessWidget(
                (screen.width - 345) / 2 + 180,
                (screen.height - 207) / 2 + 135,
                cobblemonFullPokedexScan$getSelectedFormTypeIds()
        );
        tabInfoElement = widget;
        screen.addDrawableChild(widget);

        for (int i = 0; i < tabButtons.size(); i++) {
            tabButtons.get(i).isWidgetActive = i == cobblemonFullPokedexScan$effectivenessTabIndex;
        }
        ci.cancel();
    }

    @Unique
    private List<String> cobblemonFullPokedexScan$getSelectedFormTypeIds() {
        if (selectedEntry == null || selectedForm == null) return List.of();
        Species species = PokemonSpecies.getByIdentifier(selectedEntry.getSpeciesId());
        if (species == null) return List.of();

        String displayForm = selectedForm.getDisplayForm();
        FormData form = species.getForms().stream()
                .filter(candidate -> candidate.getName().equalsIgnoreCase(displayForm))
                .findFirst()
                .orElse(species.getStandardForm());
        return PokemonTypeAdapter.getTypeIds(form.getTypes());
    }
}
