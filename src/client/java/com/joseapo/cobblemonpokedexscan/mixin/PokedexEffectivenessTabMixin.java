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
import com.joseapo.cobblemonpokedexscan.client.gui.CompactEffectivenessButton;
import com.joseapo.cobblemonpokedexscan.type.PokemonTypeAdapter;
import net.minecraft.client.gui.Element;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.text.Text;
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
        // Keep the original tab callbacks and textures but enlarge their visual
        // footprint from 8 to 10 GUI pixels. The last icon stays inside the
        // cyan area instead of crossing the grey casing.
        final float iconScale = 0.625F;
        final float centerY = y + 185.5F;
        final float firstCenter = x + (nativeTabCount >= 6 ? 194.5F : 201.0F);
        final float lastCenter = x + 318.5F;
        final float step = nativeTabCount >= 6
                ? Math.min(22.0F, (lastCenter - firstCenter - 12.0F) / Math.max(1, nativeTabCount - 1))
                : 25.0F;
        ScreenWidgetAccessor accessor = (ScreenWidgetAccessor) (Object) screen;
        for (int i = 0; i < nativeTabCount; i++) {
            ScaledButton nativeButton = tabButtons.get(i);
            float nativeWidth = nativeButton.getButtonWidth().floatValue();
            float nativeHeight = nativeButton.getButtonHeight().floatValue();
            // Leave any unusually sized icon at its original aspect ratio.
            float scale = Math.min(nativeButton.getScale() * 1.25F,
                    10.0F / Math.max(nativeWidth, nativeHeight));
            float buttonX = firstCenter + i * step - nativeWidth * scale / 2.0F;
            float buttonY = centerY - nativeHeight * scale / 2.0F;
            ScaledButton resized = new ScaledButton(
                    buttonX, buttonY,
                    nativeButton.getButtonWidth(), nativeButton.getButtonHeight(),
                    nativeButton.getResource(), scale, nativeButton.getSilent(),
                    nativeButton.getClickAction()
            );
            resized.active = nativeButton.active;
            resized.visible = nativeButton.visible;
            resized.setVisible(nativeButton.isVisible());
            resized.setWidgetActive(nativeButton.isWidgetActive());
            resized.setTooltip(nativeButton.getTooltip());
            cobblemonFullPokedexScan$fitClickBounds(resized, nativeWidth * scale, nativeHeight * scale);

            accessor.cobblemonFullPokedexScan$removeWidget(nativeButton);
            tabButtons.set(i, resized);
            accessor.cobblemonFullPokedexScan$addWidget(resized);
        }

        ScaledButton button = new ScaledButton(
                lastCenter - 5.0F, centerY - 5.0F, 16, 16,
                Identifier.of("cobblemon_full_pokedex_scan", "textures/gui/pokedex/effectiveness_tab.png"),
                iconScale, false,
                pressed -> {
                    if (tabInfoIndex == cobblemonFullPokedexScan$effectivenessTabIndex) {
                        if (cobblemonFullPokedexScan$isDiscovered()) {
                            cobblemonFullPokedexScan$selectView(EffectivenessWidget.View.OVERVIEW);
                        }
                    } else if (canSelectTab(cobblemonFullPokedexScan$effectivenessTabIndex)) {
                        cobblemonFullPokedexScan$selectedView = EffectivenessWidget.View.OVERVIEW;
                        displaytabInfoElement(cobblemonFullPokedexScan$effectivenessTabIndex, true);
                    }
                }
        );
        button.setTooltip(Tooltip.of(Text.translatable("screen.cobblemon_full_pokedex_scan.types.title")));
        cobblemonFullPokedexScan$fitClickBounds(button, 10.0F, 10.0F);
        tabButtons.add(button);
        accessor.cobblemonFullPokedexScan$addWidget(button);
    }

    @Unique
    private void cobblemonFullPokedexScan$fitClickBounds(ScaledButton button, float visualWidth, float visualHeight) {
        // The ScaledButton has its own precise hover test, but vanilla also
        // dispatches clicks/tooltips against the inherited integer rectangle.
        int left = (int) Math.floor(button.getButtonX());
        int top = (int) Math.floor(button.getButtonY());
        button.setX(left);
        button.setY(top);
        button.setWidth((int) Math.ceil(button.getButtonX() + visualWidth) - left);
        button.setHeight((int) Math.ceil(button.getButtonY() + visualHeight) - top);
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
        if (!cobblemonFullPokedexScan$isDiscovered()) {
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
        if (!cobblemonFullPokedexScan$isDiscovered()) {
            displaytabInfoElement(0, true);
            ci.cancel();
            return;
        }
        Screen screen = (Screen) (Object) this;
        cobblemonFullPokedexScan$removeEffectivenessWidget();
        cobblemonFullPokedexScan$addEffectivenessWidget(screen);
        ci.cancel();
    }

    @Unique
    private boolean cobblemonFullPokedexScan$isDiscovered() {
        return selectedEntry != null && selectedForm != null
                && CobblemonClient.INSTANCE.getClientPokedexData()
                .getEncounteredForms(selectedEntry).contains(selectedForm);
    }

    @Unique
    private void cobblemonFullPokedexScan$addEffectivenessWidget(Screen screen) {
        int x = (screen.width - 345) / 2 + 180;
        int y = (screen.height - 207) / 2 + 135;
        // Native animation and cry controls end at about baseY + 119.
        // The description begins at baseY + 135. Use only the free strip
        // between them, with a small gap above and below the buttons.
        cobblemonFullPokedexScan$receivedButton = new CompactEffectivenessButton(
                x + 1, y - 14, 67, 12,
                Text.translatable("screen.cobblemon_full_pokedex_scan.types.damage_received_tab"),
                button -> cobblemonFullPokedexScan$selectView(EffectivenessWidget.View.DAMAGE_RECEIVED)
        );
        cobblemonFullPokedexScan$dealtButton = new CompactEffectivenessButton(
                x + 70, y - 14, 67, 12,
                Text.translatable("screen.cobblemon_full_pokedex_scan.types.damage_dealt_tab"),
                button -> cobblemonFullPokedexScan$selectView(EffectivenessWidget.View.DAMAGE_DEALT)
        );

        ScreenWidgetAccessor accessor = (ScreenWidgetAccessor) (Object) screen;
        accessor.cobblemonFullPokedexScan$addWidget(cobblemonFullPokedexScan$receivedButton);
        accessor.cobblemonFullPokedexScan$addWidget(cobblemonFullPokedexScan$dealtButton);
        if (cobblemonFullPokedexScan$selectedView == EffectivenessWidget.View.OVERVIEW) {
            cobblemonFullPokedexScan$effectivenessWidget = new EffectivenessWidget(
                    x, y, cobblemonFullPokedexScan$getOverviewLines()
            );
        } else {
            cobblemonFullPokedexScan$effectivenessWidget = new EffectivenessWidget(
                    x, y, cobblemonFullPokedexScan$getSelectedFormTypeIds(), cobblemonFullPokedexScan$selectedView,
                    cobblemonFullPokedexScan$getSelectedName()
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
        List<String> lines = new java.util.ArrayList<>();
        lines.add(Text.translatable("screen.cobblemon_full_pokedex_scan.types.title").getString());
        lines.add(species.getTranslatedName().getString() + " — "
                + cobblemonFullPokedexScan$translatedTypes(cobblemonFullPokedexScan$getSelectedFormTypeIds()));
        lines.addAll(cobblemonFullPokedexScan$getEvolutionSummary(form));
        lines.add(Text.translatable("screen.cobblemon_full_pokedex_scan.types.overview_hint").getString());
        return List.copyOf(lines);
    }

    @Unique
    private String cobblemonFullPokedexScan$getSelectedName() {
        Species species = selectedEntry == null ? null
                : PokemonSpecies.getByIdentifier(selectedEntry.getSpeciesId());
        return species == null ? "" : species.getTranslatedName().getString();
    }

    @Unique
    private String cobblemonFullPokedexScan$translatedTypes(java.util.Collection<String> typeIds) {
        return typeIds.stream()
                .map(type -> Text.translatable("type.cobblemon_full_pokedex_scan." + type).getString())
                .collect(java.util.stream.Collectors.joining(" / "));
    }

    @Unique
    private List<String> cobblemonFullPokedexScan$getEvolutionSummary(FormData form) {
        java.util.Set<String> outcomes = new java.util.LinkedHashSet<>();
        java.util.Set<String> uniqueTargets = new java.util.LinkedHashSet<>();
        java.util.Set<String> possibleTypes = new java.util.LinkedHashSet<>();
        boolean unresolved = false;
        java.util.Set<String> currentTypes = new java.util.LinkedHashSet<>(cobblemonFullPokedexScan$getSelectedFormTypeIds());
        for (Evolution evolution : form.getEvolutions()) {
            String targetId = evolution.getResult().getSpecies();
            if (targetId == null || targetId.isBlank()) {
                unresolved = true;
                continue;
            }
            String targetFormName = evolution.getResult().getForm();
            String key = targetId.toLowerCase(java.util.Locale.ROOT) + ":"
                    + (targetFormName == null ? "" : targetFormName.toLowerCase(java.util.Locale.ROOT));
            if (uniqueTargets.contains(key)) continue;
            Species target = null;
            Identifier identifier = Identifier.tryParse(targetId);
            if (identifier != null) target = PokemonSpecies.getByIdentifier(identifier);
            if (target == null) target = PokemonSpecies.getByName(targetId);
            if (target == null) {
                unresolved = true;
                continue;
            }
            FormData targetForm = targetFormName == null || targetFormName.isBlank()
                    ? target.getStandardForm() : target.getFormByName(targetFormName);
            if (targetForm == null) {
                unresolved = true;
                continue;
            }
            uniqueTargets.add(key);
            java.util.Set<String> nextTypes = new java.util.LinkedHashSet<>(PokemonTypeAdapter.getTypeIds(targetForm.getTypes()));
            possibleTypes.add(cobblemonFullPokedexScan$translatedTypes(nextTypes));
            if (currentTypes.equals(nextTypes)) outcomes.add("same");
            else if (nextTypes.size() > currentTypes.size() && nextTypes.containsAll(currentTypes)) outcomes.add("adds");
            else if (currentTypes.size() > nextTypes.size() && currentTypes.containsAll(nextTypes)) outcomes.add("loses");
            else outcomes.add("changes");
        }
        int count = uniqueTargets.size();
        if (unresolved) {
            return List.of(Text.translatable("screen.cobblemon_full_pokedex_scan.types.evolution_unknown").getString());
        }
        if (count == 0) return List.of(Text.translatable(
                "screen.cobblemon_full_pokedex_scan.types.evolution_none").getString());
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
                case "loses" -> "screen.cobblemon_full_pokedex_scan.types.evolution_loses";
                default -> "screen.cobblemon_full_pokedex_scan.types.evolution_changes";
            };
        }
        return List.of(countLine + " " + Text.translatable(detailKey).getString(),
                Text.translatable("screen.cobblemon_full_pokedex_scan.types.evolution_possible_types",
                        String.join(", ", possibleTypes)).getString());
    }

    @Unique
    private void cobblemonFullPokedexScan$selectView(EffectivenessWidget.View view) {
        if (!cobblemonFullPokedexScan$isDiscovered()) return;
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
