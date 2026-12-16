package com.joseapo.cobblemonpokedexscan.mixin;

import com.cobblemon.mod.common.api.pokedex.entry.PokedexEntry;
import com.cobblemon.mod.common.api.pokedex.entry.PokedexForm;
import com.cobblemon.mod.common.api.pokemon.PokemonSpecies;
import com.cobblemon.mod.common.client.CobblemonClient;
import com.cobblemon.mod.common.client.gui.pokedex.PokedexGUI;
import com.cobblemon.mod.common.client.gui.pokedex.ScaledButton;
import com.cobblemon.mod.common.client.gui.pokedex.widgets.DescriptionWidget;
import com.cobblemon.mod.common.pokemon.FormData;
import com.cobblemon.mod.common.pokemon.Species;
import com.cobblemon.mod.common.api.pokemon.evolution.Evolution;
import com.joseapo.cobblemonpokedexscan.client.gui.EffectivenessWidget;
import com.joseapo.cobblemonpokedexscan.type.PokemonTypeAdapter;
import net.minecraft.client.gui.Element;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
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
    @Shadow public abstract boolean canSelectTab(int tabIndex);
    @Shadow public abstract void displaytabInfoElement(int tabIndex, boolean update);

    @Unique private int cobblemonFullPokedexScan$effectivenessTabIndex = -1;
    @Unique private EffectivenessWidget cobblemonFullPokedexScan$effectivenessWidget;
    @Unique private ButtonWidget cobblemonFullPokedexScan$receivedButton;
    @Unique private ButtonWidget cobblemonFullPokedexScan$dealtButton;
    @Unique private EffectivenessWidget.View cobblemonFullPokedexScan$selectedView = EffectivenessWidget.View.OVERVIEW;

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
                ScaledButton nativeButton = tabButtons.get(i);
                float buttonX = start + (i * step);
                // ScaledButton draws/hit-tests with buttonX but Minecraft Button
                // dispatches clicks using its inherited x field. Keep both aligned.
                nativeButton.setButtonX(buttonX);
                nativeButton.setX((int) buttonX);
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
        ((ScreenWidgetAccessor) (Object) screen).cobblemonFullPokedexScan$addWidget(button);
    }

    @Inject(method = "displaytabInfoElement", at = @At("HEAD"), cancellable = true)
    private void cobblemonFullPokedexScan$displayEffectivenessTab(
            int tabIndex, boolean update, CallbackInfo ci) {
        // Cobblemon may select an entry with no encountered forms on a fresh Pokédex.
        // Its native display method calls caughtForms.contains(selectedForm), which
        // throws when selectedForm is null. Keep a harmless display-form fallback;
        // native knowledge gates still decide what information is visible.
        if (selectedForm == null && selectedEntry != null) {
            PokedexForm fallbackForm = selectedEntry.getForms().stream()
                    .findFirst()
                    .orElseGet(PokedexForm::new);
            if (selectedEntry.getForms().isEmpty()) {
                Species fallbackSpecies = PokemonSpecies.getByIdentifier(selectedEntry.getSpeciesId());
                if (fallbackSpecies != null && fallbackSpecies.getStandardForm() != null) {
                    fallbackForm.setDisplayForm(fallbackSpecies.getStandardForm().getName());
                }
            }
            selectedForm = fallbackForm;
        }

        cobblemonFullPokedexScan$removeEffectivenessWidget();
        if (tabIndex != cobblemonFullPokedexScan$effectivenessTabIndex
                || cobblemonFullPokedexScan$effectivenessTabIndex < 0) return;

        // A selection change can call displaytabInfoElement directly, bypassing
        // canSelectTab(). Do not let the custom panel reveal types for an
        // undiscovered species/form.
        boolean formDiscovered = selectedEntry != null && selectedForm != null
                && CobblemonClient.INSTANCE.getClientPokedexData()
                .getEncounteredForms(selectedEntry).contains(selectedForm);
        if (!formDiscovered) {
            displaytabInfoElement(0, update);
            ci.cancel();
            return;
        }

        // Let Cobblemon clean up its own active panel and any native sub-buttons.
        displaytabInfoElement(0, false);
        Screen screen = (Screen) (Object) this;
        for (Element child : List.copyOf(screen.children())) {
            if (child instanceof DescriptionWidget) {
                ((ScreenWidgetAccessor) (Object) screen).cobblemonFullPokedexScan$removeWidget(child);
            }
        }

        tabInfoIndex = cobblemonFullPokedexScan$effectivenessTabIndex;
        cobblemonFullPokedexScan$addEffectivenessWidget(screen);
        for (int i = 0; i < tabButtons.size(); i++) {
            tabButtons.get(i).setWidgetActive(i == cobblemonFullPokedexScan$effectivenessTabIndex);
        }
        ci.cancel();
    }

    @Inject(method = "updateTabInfoElement", at = @At("HEAD"), cancellable = true)
    private void cobblemonFullPokedexScan$refreshEffectivenessWidget(CallbackInfo ci) {
        if (tabInfoIndex != cobblemonFullPokedexScan$effectivenessTabIndex
                || cobblemonFullPokedexScan$effectivenessTabIndex < 0) return;
        Screen screen = (Screen) (Object) this;
        cobblemonFullPokedexScan$removeEffectivenessWidget();
        cobblemonFullPokedexScan$addEffectivenessWidget(screen);
        ci.cancel();
    }

    @Unique
    private void cobblemonFullPokedexScan$addEffectivenessWidget(Screen screen) {
        int x = (screen.width - 345) / 2 + 180;
        int y = (screen.height - 207) / 2 + 135;
        cobblemonFullPokedexScan$receivedButton = ButtonWidget.builder(
                net.minecraft.text.Text.translatable("screen.cobblemon_full_pokedex_scan.types.damage_received_tab"),
                button -> cobblemonFullPokedexScan$selectView(EffectivenessWidget.View.DAMAGE_RECEIVED)
        ).dimensions(x, y - 14, 84, 18).build();
        cobblemonFullPokedexScan$dealtButton = ButtonWidget.builder(
                net.minecraft.text.Text.translatable("screen.cobblemon_full_pokedex_scan.types.damage_dealt_tab"),
                button -> cobblemonFullPokedexScan$selectView(EffectivenessWidget.View.DAMAGE_DEALT)
        ).dimensions(x + 88, y - 14, 84, 18).build();

        ScreenWidgetAccessor accessor = (ScreenWidgetAccessor) (Object) screen;
        accessor.cobblemonFullPokedexScan$addWidget(cobblemonFullPokedexScan$receivedButton);
        accessor.cobblemonFullPokedexScan$addWidget(cobblemonFullPokedexScan$dealtButton);
        if (cobblemonFullPokedexScan$selectedView == EffectivenessWidget.View.OVERVIEW) {
            cobblemonFullPokedexScan$effectivenessWidget = new EffectivenessWidget(
                    x, y - 72, cobblemonFullPokedexScan$getOverviewLines()
            );
        } else {
            cobblemonFullPokedexScan$effectivenessWidget = new EffectivenessWidget(
                    x, y, cobblemonFullPokedexScan$getSelectedFormTypeIds(), cobblemonFullPokedexScan$selectedView
            );
        }
        accessor.cobblemonFullPokedexScan$addWidget(cobblemonFullPokedexScan$effectivenessWidget);
    }

    @Unique
    private List<String> cobblemonFullPokedexScan$getOverviewLines() {
        Species species = selectedEntry == null
                ? null : PokemonSpecies.getByIdentifier(selectedEntry.getSpeciesId());
        if (species == null || selectedForm == null) {
            return List.of(net.minecraft.text.Text.translatable(
                    "screen.cobblemon_full_pokedex_scan.types.unknown").getString());
        }
        FormData form = species.getForms().stream()
                .filter(candidate -> candidate.getName().equalsIgnoreCase(selectedForm.getDisplayForm()))
                .findFirst().orElse(species.getStandardForm());
        String name = species.getTranslatedName().getString();
        String types = cobblemonFullPokedexScan$getSelectedFormTypeIds().stream()
                .map(type -> net.minecraft.text.Text.translatable("type.cobblemon_full_pokedex_scan." + type).getString())
                .collect(java.util.stream.Collectors.joining(" / "));
        return List.of(
                net.minecraft.text.Text.translatable("screen.cobblemon_full_pokedex_scan.types.overview_name", name).getString(),
                net.minecraft.text.Text.translatable("screen.cobblemon_full_pokedex_scan.types.overview_types", types).getString(),
                cobblemonFullPokedexScan$getEvolutionSummary(form),
                net.minecraft.text.Text.translatable("screen.cobblemon_full_pokedex_scan.types.overview_hint").getString()
        );
    }

    @Unique
    private String cobblemonFullPokedexScan$getEvolutionSummary(FormData form) {
        java.util.Set<String> outcomes = new java.util.LinkedHashSet<>();
        java.util.Set<String> uniqueTargets = new java.util.LinkedHashSet<>();
        java.util.Set<String> currentTypes = new java.util.LinkedHashSet<>(cobblemonFullPokedexScan$getSelectedFormTypeIds());
        for (Evolution evolution : form.getEvolutions()) {
            String targetId = evolution.getResult().getSpecies();
            if (targetId == null || targetId.isBlank()) continue;
            String targetFormName = evolution.getResult().getForm();
            String key = targetId.toLowerCase(java.util.Locale.ROOT) + ":"
                    + (targetFormName == null ? "" : targetFormName.toLowerCase(java.util.Locale.ROOT));
            if (uniqueTargets.contains(key)) continue;
            Species target = null;
            Identifier identifier = Identifier.tryParse(targetId);
            if (identifier != null) target = PokemonSpecies.getByIdentifier(identifier);
            if (target == null) target = PokemonSpecies.getByName(targetId);
            if (target == null) continue;
            uniqueTargets.add(key);
            FormData targetForm = targetFormName == null
                    ? target.getStandardForm() : target.getFormByName(targetFormName);
            java.util.Set<String> nextTypes = new java.util.LinkedHashSet<>(PokemonTypeAdapter.getTypeIds(targetForm.getTypes()));
            if (currentTypes.equals(nextTypes)) outcomes.add("same");
            else if (nextTypes.size() > currentTypes.size() && nextTypes.containsAll(currentTypes)) outcomes.add("adds");
            else outcomes.add("changes");
        }
        int count = uniqueTargets.size();
        if (count == 0) return net.minecraft.text.Text.translatable(
                "screen.cobblemon_full_pokedex_scan.types.evolution_none").getString();
        String countLine = net.minecraft.text.Text.translatable(
                count == 1 ? "screen.cobblemon_full_pokedex_scan.types.evolution_count_one"
                        : "screen.cobblemon_full_pokedex_scan.types.evolution_count_many", count).getString();
        String detailKey;
        if (outcomes.size() != 1) {
            detailKey = "screen.cobblemon_full_pokedex_scan.types.evolution_varies";
        } else {
            detailKey = switch (outcomes.iterator().next()) {
                case "same" -> "screen.cobblemon_full_pokedex_scan.types.evolution_same";
                case "adds" -> "screen.cobblemon_full_pokedex_scan.types.evolution_adds";
                default -> "screen.cobblemon_full_pokedex_scan.types.evolution_changes";
            };
        }
        return countLine + " " + net.minecraft.text.Text.translatable(detailKey).getString();
    }

    @Unique
    private void cobblemonFullPokedexScan$selectView(EffectivenessWidget.View view) {
        cobblemonFullPokedexScan$selectedView = view;
        Screen screen = (Screen) (Object) this;
        cobblemonFullPokedexScan$removeEffectivenessWidget();
        cobblemonFullPokedexScan$addEffectivenessWidget(screen);
    }

    @Unique
    private void cobblemonFullPokedexScan$removeEffectivenessWidget() {
        ScreenWidgetAccessor accessor = (ScreenWidgetAccessor) (Object) (Screen) (Object) this;
        if (cobblemonFullPokedexScan$effectivenessWidget != null) {
            accessor.cobblemonFullPokedexScan$removeWidget(cobblemonFullPokedexScan$effectivenessWidget);
            cobblemonFullPokedexScan$effectivenessWidget = null;
        }
        if (cobblemonFullPokedexScan$receivedButton != null) {
            accessor.cobblemonFullPokedexScan$removeWidget(cobblemonFullPokedexScan$receivedButton);
            cobblemonFullPokedexScan$receivedButton = null;
        }
        if (cobblemonFullPokedexScan$dealtButton != null) {
            accessor.cobblemonFullPokedexScan$removeWidget(cobblemonFullPokedexScan$dealtButton);
            cobblemonFullPokedexScan$dealtButton = null;
        }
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
