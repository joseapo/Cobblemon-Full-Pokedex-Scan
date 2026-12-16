# Native Cobblemon Pokédex GUI integration notes (1.7.3)

## Scope and source

These notes target Minecraft 1.21.1, Fabric, Cobblemon 1.7.3, Java 21.
The inspected Cobblemon source is the 1.7.3 source mirror at
`MayIHaveK/cobblemon-1.7.3`, under
`common/src/main/kotlin/com/cobblemon/mod/common/client/gui/pokedex/`.
The relevant classes are `PokedexGUI`, `PokedexGUIConstants`,
`widgets/PokemonInfoWidget`, and the five information widgets.

This is source inspection, not an in-game integration test. Any Mixin target,
descriptor, injection point, and widget lifecycle must still be checked against
the exact remapped 1.7.3 runtime jar before release.

## Verified native layout

- `PokedexGUI` owns the selected `PokedexEntry` and `PokedexForm`, creates
  the `PokemonInfoWidget`, creates the lower information tab buttons, and
  selects the lower information widget.
- `PokedexGUIConstants` defines five current tabs:
  description (0), abilities (1), size (2), stats (3), and drops (4).
- The native tab icon array contains five icons. `setUpTabs()` positions them
  using a 25-pixel horizontal step. The source contains a commented alternate
  spacing for six tabs, which suggests a sixth slot was considered, but does
  not itself prove that a sixth tab fits every supported screen scale.
- `displaytabInfoElement()` creates the widget for the selected tab and
  `updateTabInfoElement()` fills it from the selected species form.
- The five tab datasets are read from the selected Cobblemon `FormData`, not
  from the player's native caught-history record:
  - Description: `form.pokedex`.
  - Abilities: `form.abilities` and each ability template.
  - Size: `form.height`, `form.weight`, and `form.baseScale`.
  - Stats: `form.baseStats` and `form.riding`.
  - Drops: `form.drops`.
- This is important: the native caught-form lookup is a visibility gate. Once
  the gate permits display, the actual information comes from species/form
  metadata. Therefore a temporary GUI-only extension of the visible-form
  results can reveal the existing five tabs without inventing or copying
  Pokédex content into the player's native caught record.
- `PokemonInfoWidget.updateType()` reads `FormData.primaryType` and
  `FormData.secondaryType`; the portrait already displays form-specific type
  icons. This is a useful reference for the new type view, but is not enough
  for calculating live battle/Mega Showdown type changes.
- `PokedexGUI.canSelectTab()` allows a tab when the selected form is in
  the native encountered forms. This is distinct from the caught-form condition
  used by `updateTabInfoElement()`.

## Critical knowledge-gating distinction

The native GUI uses two separate native checks:

1. Tab navigation: selected form must be in
   `clientPokedexData.getEncounteredForms(entry)`.
2. Native detail population: selected form must be in
   `clientPokedexData.getCaughtForms(entry)`.

Changing only tab navigation is insufficient: native detail population still
requires caught status. The project must not fake or mutate Cobblemon's native
caught records to bypass this condition.

The custom scan/caught record is server-authoritative and player-specific. The
client integration builds a temporary view of forms that are either scanned or
caught in this mod, and supplies that view only while the native Pokédex screen
is active. This lets the five existing tabs pass their native visibility gate
without changing native progress, counters, filters, or caught indicators.

Unknown forms remain hidden. Exact species + form identity is used to decide
which native form entries become visible, subject to the native display-form
mapping described below.

## Important distinction: actual form vs. displayed form

Cobblemon's `PokedexForm` has two different concepts:

- `unlockForms`: the actual form names/aspects that unlock a Pokédex display
  entry.
- `displayForm`: the form name used by the GUI to choose the form metadata
  shown in its panels.

These are not guaranteed to be one-to-one. Cobblemon's dex-entry-additions
format explicitly supports a hidden form that is not displayed separately:
it can reuse an existing `displayForm` while listing the hidden form in
`unlockForms`. For example, a hidden form can unlock the `Normal` display
entry. This is intentional native grouping, not proof that the two actual
forms are identical.

The current mod lookup is exact at the progress layer: it checks the saved
`speciesId` and actual `formId` against the candidate `PokedexForm.unlockForms`.
It does not add the other `unlockForms` values to scanned/caught history.
However, the native GUI may still show the metadata associated with the shared
`displayForm`. That means exact progress isolation and exact displayed
metadata are separate guarantees.

**Do not claim that every grouped/hidden form currently displays its own
actual form metadata.** Before extending this behavior, test a species entry
where two actual form identifiers map to one display form. Confirm what
Cobblemon intends that shared display entry to show. If separate metadata is
required, the mod will need a dedicated selected-actual-form view rather than
only returning native `PokedexForm` display entries.

## Current first-pass implementation

- `AbstractPokedexManagerMixin` augments the results of
  `getEncounteredForms` and `getCaughtForms` only while the current screen is
  `PokedexGUI`.
- The temporary list includes forms researched by this mod through either
  scanning or catching. It reuses the original `PokedexForm` objects and does
  not mutate Cobblemon's underlying manager or records.
- `PokemonInfoWidgetMixin` reveals the species portrait/name when this mod
  has scanned a form, while preserving native caught status for the native
  caught icon. The type display is separately allowed for a form researched
  by this mod.
- CI for the first-pass implementation commit
  `fd702d1ce41f9b3020d54812ef6e672860ea60f1` completed successfully:
  https://github.com/joseapo/Cobblemon-Full-Pokedex-Scan/actions/runs/49710623775
- CI success confirms the code compiles and automated tests pass; it does not
  prove the mixins work correctly in a live Cobblemon client.

## Recommended next integration steps

- Confirm the exact 1.7.3 runtime class names, method descriptors, and access
  modifiers for every Mixin target against the runtime jar.
- Verify custom progress sync is available on the client before the Pokédex
  can render researched details.
- Verify changing selected form refreshes the lookup and never reuses the
  previous form's visibility.
- Add tests for multiple actual form identifiers grouped under one
  `displayForm`; ensure scanning one does not mark the others as researched.
- Decide whether a shared native display form should show its shared metadata
  or whether the mod needs a separate view of the exact scanned actual form.
- Verify unknown, scanned-only, and caught states render independently.
- Verify native caught totals, filters, and caught indicators remain unchanged.
- Add a dedicated effectiveness view only after the existing layout and tab
  bounds are verified. Do not reuse the stats tab in a way that hides or
  replaces base stats.
- Keep offensive and defensive effectiveness clearly separate. Use the
  selected form's types for the Pokédex view; use live `Pokemon.types` for
  battle-time calculations.
- Do not assume Mega Showdown's active battle transformation is represented
  identically in the Pokédex form selector. Mega runtime behavior remains a
  separate compatibility test.

## In-game verification still required

- Open the native Pokédex with an unknown species/form: details remain hidden.
- Scan a wild form without catching it: description, abilities, size, stats,
  drops, and types become visible, but caught indicators and native caught
  totals remain unchanged.
- Catch the form: native caught display remains correct.
- Switch between regional and cosmetic forms: visibility follows the exact
  form's own progress.
- Test a hidden form that intentionally shares a `displayForm` with another
  actual form, and verify the displayed metadata is understood and correct.
- Change language: progress and form identity remain unchanged.
- Confirm the new view does not overlap existing widgets at supported GUI
  scales and resolutions.

## Source references inspected

- `PokedexGUI.kt`: native screen lifecycle, tab creation, tab selection,
  knowledge gating, selected-form updates, and all five data assignments.
- `PokedexGUIConstants.kt`: current five tab indices and screen dimensions.
- `widgets/PokemonInfoWidget.kt`: selected form, displayed type icons, and
  form-specific type selection.
- `DescriptionWidget.kt`, `AbilitiesWidget.kt`, `SizeWidget.kt`,
  `StatsWidget.kt`, and `DropsScrollingWidget.kt`: native information
  presentation widgets.
- Cobblemon dex-entry-additions documentation: hidden forms can intentionally
  reuse a display form while listing the hidden identifier in `unlockForms`.

The source mirror is useful for understanding the 1.7.3 implementation. Before
shipping, cross-check every runtime integration detail against the exact
Cobblemon 1.7.3 artifact used by the mod build.

## Sixth-tab feasibility review (source-level, Cobblemon 1.7.3)

The exact 1.7.3 `PokedexGUI.kt` source confirms that a sixth tab is a realistic option and does not require replacing a native tab:

- `tabButtons` is a mutable list owned by the screen; `setUpTabs()` creates the five native `ScaledButton` instances and adds them as renderable widgets.
- The source already contains a commented six-tab layout for both the tab buttons and the selected-tab arrow:
  - buttons: `x + 190.5F + (i * 22F)`
  - selected arrow: `(x + 191.5 + (22 * tabInfoIndex)) / SCALE`
- The current five-tab positions use a 25-pixel step. The six-tab layout compresses the row to a 22-pixel step and reserves a sixth slot. This is direct evidence that the Cobblemon UI author considered a six-tab arrangement, though supported GUI scales/resolutions still need runtime testing.
- `tabInfoIndex` and `tabInfoElement` are exposed on the Kotlin screen class, and `displaytabInfoElement(index)` / `updateTabInfoElement()` provide the existing lifecycle for swapping and refreshing a panel.
- The native data switch currently handles indices 0–4. A custom index 5 therefore needs its own widget creation and update path; it must not map to or overwrite `TAB_STATS`.
- The selected-tab arrow and active-state logic both depend on `tabInfoIndex` and the button list. A robust integration must keep those in sync and must guard the custom panel against the native five-case casts in `updateTabInfoElement()`.
- The native tab button list is private, but the screen exposes normal widget registration. A small mixin can add a sixth `ScaledButton` after native `setUpTabs()`; the click handler can select index 5 and open the custom panel. To obtain the intended spacing, the five existing buttons must also be repositioned to the documented six-tab coordinates, or the sixth tab should be placed in a separate compact subtab area instead.

### Recommended low-complexity implementation path

1. Keep all five native tabs and their widgets untouched.
2. Add one custom `Efectividad` button using the already documented six-tab spacing, with a small icon owned by this mod.
3. Add a dedicated custom effectiveness widget in the same lower information area. It reads the selected form's `FormData.primaryType` and `secondaryType`, then uses the already tested `TypeEffectivenessViewModel` to render separate defensive and offensive groups.
4. Handle index 5 entirely in the custom mixin/widget path. Do not pass index 5 through the native five-way `updateTabInfoElement()` casts.
5. Preserve the native knowledge gate: the panel is available only for scanned/caught forms already made visible by this mod's temporary GUI view.
6. Verify screen sizes and GUI scales in-game before calling the layout complete.

This is a source-level feasibility conclusion only. The sixth tab has **not** yet been implemented or runtime-tested. If the custom sixth panel requires invasive changes to native widget lifecycle or causes layout problems, use a small secondary tab inside the details panel rather than changing the five native tabs.


## Form-type source confirmed for the effectiveness panel

A further source check of the exact Cobblemon 1.7.3 `FormData.kt` confirms that `FormData` exposes a public `types: Iterable<ElementalType>` getter. It is built from the form's `primaryType` and `secondaryType`, including the native fallback rules for unspecified form types.

This means the Pokédex effectiveness panel can calculate from the selected `FormData.getTypes()` directly. It does not need to find a spawned Pokémon, inspect the player's party, or construct a temporary Pokémon just to read its typing. That is the correct source for a static Pokédex entry and naturally follows the selected display form's metadata.

The existing `PokemonTypeAdapter.getTypeIds(Pokemon)` remains appropriate for live Pokémon/battle checks, because it reads the active runtime form. The UI integration should add a small adapter overload for `Iterable<ElementalType>` (or adapt the form's type IDs at the widget boundary) rather than changing the live-Pokémon method's semantics.

Important boundary: a Pokédex form entry represents form metadata, not necessarily an active battle transformation supplied by another mod. Mega Showdown's live battle type override must continue to be checked separately in battle/runtime compatibility tests.

## Effectiveness view-model contract correction

The offensive view-model contract has been tightened before connecting it to the GUI:

- Defensive grouping takes the selected Pokémon's one or two defending types and groups all supported attacking types by damage received.
- Offensive grouping now takes exactly one of the selected Pokémon's attacking types and groups all supported target types by damage dealt.
- For a dual-type Pokémon, the panel must call offensive grouping once for each of its types and label those two result sets separately. It must not combine the Pokémon's two attacking types into one multiplier, because the player chooses a move type rather than attacking with both types at once.
- Each offensive result now contains the target type as its typeId; the attack type is the section heading. This makes the UI's meaning unambiguous.
- Tests verify complete coverage of the supported target types, no duplicates, and representative Fire matchups.

This correction was necessary because the earlier draft accepted one or two attacking types plus one or two defending types, which only described matchups against a single target's typing. That was not enough to populate the Pokédex's offensive reference table across all target types.

The GUI should display separate headings such as **Ataques de tipo Fuego** and **Ataques de tipo Volador**, with the multiplier groups beneath each heading. The defensive section remains a single combined calculation for the selected form's actual one or two types.

## Pokédex panel data model prepared

The implementation now includes a direct `PokemonTypeAdapter.getTypeIds(Iterable<ElementalType>)` overload. Static Pokédex form metadata can be adapted directly from `FormData.getTypes()`; the live `Pokemon` overload delegates to the same validation path and keeps its active-form semantics.

`TypeEffectivenessPanelModel.fromTypeIds(...)` now builds the complete data contract required by the custom panel:

- One defensive grouping combining the selected form's one or two types.
- One independent offensive section per selected form type.
- Every offensive section covers all supported target types exactly once.
- Type IDs remain stable technical identifiers; rendering and localization stay outside this model.

Automated tests cover dual-type separation, combined defensive weakness (including Rock's 4× multiplier for Fire/Flying), complete offensive target coverage, and invalid type collections.

This is data preparation only. The native sixth button, panel widget, icon, arrow positioning, and in-game layout have not yet been implemented or runtime-tested.

## Native moves tab discrepancy confirmed (Cobblemon 1.7.3 source)

A second focused source inspection clarified the tab count and the apparent sixth native section:

- The shipped `PokedexGUI` tab icon array currently registers five tabs: Description, Abilities, Size, Stats, and Drops.
- `PokedexGUIConstants` defines only indices 0 through 4.
- The source contains a commented-out `TAB_MOVES` branch in `updateTabInfoElement()`; it is not an active sixth Pokédex tab in this source version.
- The commented branch calls `form.moves.getLevelUpMovesUpTo(100)`, confirming the intended data source for a level-up moves reference.
- `FormData.moves` exposes the form's `Learnset`, falling back to the species learnset when the form does not override it.
- Each `MoveTemplate` provides the move display name, type, category, power, accuracy, base PP, maximum PP, and description. The learnset also preserves the level at which each level-up move is learned.

Implementation decision:
1. Preserve the five active Cobblemon tabs exactly as they are.
2. Restore/add the intended Moves reference as the sixth tab, using the selected form's level-up learnset through level 100. Display move name, type/category, power, accuracy, base PP and maximum PP; retain the level learned where it is available.
3. Add Efectividad as the seventh tab.
4. Keep both additions within the native Pokédex detail area and preserve the original caught/scan knowledge gate.

This avoids silently dropping the Moves section the player expects. It is a small native UI extension, not evidence that Cobblemon 1.7.3 currently ships six active Pokédex tabs.

## Scrollable effectiveness widget source-set correction

The first CI build of the new scrollable effectiveness widget failed because the widget extends Cobblemon's client-only `InfoTextScrollWidget`, but the file was initially placed under `src/main/java`. The project uses split Fabric source sets. The widget has therefore been moved to `src/client/java`, and its translation lookup uses Yarn's client-side `net.minecraft.text.Text` mapping. The corrected placement is awaiting CI verification.
