# Native Cobblemon Pokédex GUI integration notes (1.7.3)

## Scope and source

These notes target Minecraft 1.21.1, Fabric, Cobblemon 1.7.3, Java 21.
The inspected Cobblemon source is the 1.7.3 source mirror at
`MayIHaveK/cobblemon-1.7.3`, under
`common/src/main/kotlin/com/cobblemon/mod/common/client/gui/pokedex/`.
The relevant classes are `PokedexGUI`, `PokedexGUIConstants`,
`widgets/PokemonInfoWidget`, and `widgets/StatsWidget`.

This is source inspection, not an in-game integration test. Any Mixin target,
descriptor, injection point, and widget lifecycle must still be checked against
the exact remapped 1.7.3 runtime jar before implementation.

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
- `PokemonInfoWidget.updateType()` reads `FormData.primaryType` and
  `FormData.secondaryType`; the portrait already displays form-specific type
  icons. This is a useful reference for the new type view, but is not enough
  for calculating live battle/Mega Showdown type changes.
- `PokedexGUI.canSelectTab()` allows a tab when the selected form is in the
  native encountered forms. This is distinct from the caught-form condition
  used by `updateTabInfoElement()`.

## Critical knowledge-gating distinction

The native GUI uses two separate native checks:

1. Tab navigation: selected form must be in
   `clientPokedexData.getEncounteredForms(entry)`.
2. Native detail population: selected form must be in
   `clientPokedexData.getCaughtForms(entry)`.

If the project must reveal full details after its own scan without catching,
changing only the tab navigation check is insufficient: the native detail
population still requires caught status. The project must not fake or mutate
Cobblemon's native caught records to bypass this condition.

The custom scan record is server-authoritative and player-specific. A safe
integration must consult the custom synchronized scan state for the exact
species + form and permit detail rendering when either:
- Cobblemon's native caught-form check is true, or
- this mod's own scanned-form check is true.

Unknown forms must continue to show placeholders. A scan must never change
native caught counts, native caught filters, or native caught icons.

## Recommended integration seam

Prefer a narrow client-side compatibility layer around the native
`PokedexGUI` rather than replacing the whole screen:

- Read the currently selected native entry and form.
- Resolve the same stable species/form identity used by the server progress
  model; do not use translated display names.
- Read only the local player's synchronized scan/caught progress.
- Allow the existing information widgets to display form metadata when the
  exact form is scanned or caught, while preserving the native caught state
  and counters.
- Add a dedicated effectiveness view only after the existing layout and tab
  bounds are verified. Do not reuse the stats tab in a way that hides or
  replaces base stats.
- Keep offensive and defensive effectiveness clearly separate. Use the
  selected form's types for the Pokédex view; use the live Pokémon's
  `Pokemon.types` for battle-time calculations.
- Do not assume Mega Showdown's active battle transformation is represented
  identically in the Pokédex form selector. Mega runtime behavior remains a
  separate compatibility test.

## Tests still required

### Automated/source-level
- Verify the exact 1.7.3 runtime class names, method descriptors, and access
  modifiers for every Mixin target.
- Verify that the custom progress sync is available on the client before
  the Pokédex can render scanned details.
- Verify that changing selected form refreshes the custom scan lookup and
  never reuses the previous form's visibility.
- Verify that unknown, scanned-only, and caught states render independently.
- Verify that native caught totals and filters remain unchanged.

### In-game
- Open the native Pokédex with an unknown species/form: details remain hidden.
- Scan a wild form without catching it: details become visible, but caught
  indicators and native caught totals remain unchanged.
- Catch the form: native caught display remains correct.
- Switch between regional and cosmetic forms: visibility follows the exact
  form's own progress.
- Change language: progress and form identity remain unchanged.
- Confirm the new view does not overlap existing widgets at supported GUI
  scales and resolutions.

## Source references inspected

- `PokedexGUI.kt`: native screen lifecycle, tab creation, tab selection,
  knowledge gating, and selected-form updates.
- `PokedexGUIConstants.kt`: current five tab indices and screen dimensions.
- `widgets/PokemonInfoWidget.kt`: selected form, displayed type icons, and
  form-specific type selection.
- `widgets/StatsWidget.kt`: existing stats panel and its navigation controls.

The source mirror is useful for understanding the 1.7.3 implementation. Before
shipping, cross-check every runtime integration detail against the exact
Cobblemon 1.7.3 artifact used by the mod build.
