package com.joseapo.cobblemonpokedexscan.mixin;

import com.cobblemon.mod.common.api.pokedex.entry.PokedexEntry;
import com.cobblemon.mod.common.api.pokedex.entry.PokedexForm;
import com.cobblemon.mod.common.api.pokemon.PokemonSpecies;
import com.cobblemon.mod.common.client.gui.pokedex.PokedexGUI;
import com.cobblemon.mod.common.client.gui.pokedex.ScaledButton;
import com.cobblemon.mod.common.client.gui.pokedex.widgets.DescriptionWidget;
import com.cobblemon.mod.common.pokemon.FormData;
import com.cobblemon.mod.common.pokemon.Species;
import com.joseapo.cobblemonpokedexscan.client.gui.EffectivenessWidget;
import com.joseapo.cobblemonpokedexscan.type.PokemonTypeAdapter;
import net.minecraft.client.gui.Drawable;
import net.minecraft.client.gui.Element;
import net.minecraft.client.gui.Selectable;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.gen.Invoker;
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
    @Shadow public abstract boolean canSelectTab(int tabIndex);
    @Shadow public abstract void displaytabInfoElement(int tabIndex, boolean update);

    @Invoker("addDrawableChild")
    protected abstract <T extends Element & Drawable & Selectable> T cobblemonFullPokedexScan$addWidget(T widget);

    @Invoker("remove")
    protected abstract void cobblemonFullPokedexScan$removeWidget(Element widget);

    @Unique private int cobblemonFullPokedexScan$effectivenessTabIndex = -1;

    @Inject(method = "setUpTabs", at = @At("TAIL"))
    private void cobblemonFullPokedexScan$addEffectivenessTab(CallbackInfo ci) {
        int nativeTabCount = tabButtons.size();
        cobblemonFullPokedexScan$effectivenessTabIndex = nativeTabCount;
        Screen screen = (Screen) (Object) this;
        float x = (screen.width - 345) / 2.0F;
        float y = (screen.height - 207) / 2.0F;
        float step = nativeTabCount >= 6 ? 22.0F : 25.0F;
        float start = nativeTabCount >= 6 ? x + 190.5F : x + 197.0F;
        if (nativeTabCount >= 6) {
            for (int i = 0; i < nativeTabCount; i++) {
                tabButtons.get(i).buttonX = start + (i * step);
            }
        }

        ScaledButton button = new ScaledButton(
                start + (nativeTabCount * step), y + 181.5F, 16, 16,
                Identifier.of("cobblemon_full_pokedex_scan", "textures/gui/pokedex/effectiveness_tab.png"),
                0.5F, false,
                pressed -> {
                    if (canSelectTab(cobblemonFullPokedexScan$effectivenessTabIndex)) {
                        displaytabInfoElement(cobblemonFullPokedexScan$effectivenessTabIndex, true);
                    }
                }
        );
        tabButtons.add(button);
        cobblemonFullPokedexScan$addWidget(button);
    }

    @Inject(method = "displaytabInfoElement", at = @At("HEAD"), cancellable = true)
    private void cobblemonFullPokedexScan$displayEffectivenessTab(
            int tabIndex, boolean update, CallbackInfo ci) {
        if (tabIndex != cobblemonFullPokedexScan$effectivenessTabIndex
                || cobblemonFullPokedexScan$effectivenessTabIndex < 0) return;

        // Ask Cobblemon to clean up any native sub-buttons and its old panel.
        displaytabInfoElement(0, false);
        Screen screen = (Screen) (Object) this;
        for (Element child : List.copyOf(screen.children())) {
            if (child instanceof DescriptionWidget) {
                cobblemonFullPokedexScan$removeWidget(child);
            }
        }

        tabInfoIndex = cobblemonFullPokedexScan$effectivenessTabIndex;
        EffectivenessWidget widget = new EffectivenessWidget(
                (screen.width - 345) / 2 + 180,
                (screen.height - 207) / 2 + 135,
                cobblemonFullPokedexScan$getSelectedFormTypeIds()
        );
        cobblemonFullPokedexScan$addWidget(widget);
        for (int i = 0; i < tabButtons.size(); i++) {
            tabButtons.get(i).setWidgetActive(i == cobblemonFullPokedexScan$effectivenessTabIndex);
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
