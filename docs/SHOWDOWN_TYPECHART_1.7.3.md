# Cobblemon 1.7.3 — Showdown type chart findings

## Verified source

The Cobblemon 1.7.3 runtime artifact bundles Showdown version 16. The extracted archive contains the default type chart at `data/typechart.js` and the corresponding implementation in `sim/dex.js`.

This note records the bundled 1.7.3 data and behavior, not assumptions based on a newer Showdown release.

## `damageTaken` codes

For an attacking type (the key) against a defending type (the containing chart entry), Showdown 16 uses:

| Code | Meaning | Effectiveness modifier |
|---:|---|---:|
| `0` | Neutral damage | 0 |
| `1` | Weakness | +1 |
| `2` | Resistance | -1 |
| `3` | Immunity | handled separately |

The modifier is a stage, not a multiplier or percentage. Convert the summed stage for dual-type defenders as follows:

| Total stage | Damage multiplier |
|---:|---:|
| -2 | ¼× |
| -1 | ½× |
| 0 | 1× |
| +1 | 2× |
| +2 | 4× |

## Dual-type and immunity behavior

The bundled `sim/dex.js` implementation confirms two separate operations:

- `getEffectiveness(source, target)` adds the stage from each defending type when the target has two types.
- `getImmunity(source, target)` checks each defending type and returns false if any one of them is immune to the attacking type.

Therefore, immunity must not be treated as another stage and must not be cancelled by a weakness on the second type. Check immunity first; if the attack is not immune, sum the stages and convert the result to the multiplier table above.

## Data shape and scope

- Default chart: `data/typechart.js`, exported as `TypeChart`.
- Each defending type has a `damageTaken` object.
- Attack type names are keys such as `Fire`, `Water`, and `Rock`.
- The bundled default chart contains the standard types plus Stellar.
- `damageTaken` also contains non-type keys for conditions or abilities (for example `brn`, `par`, `powder`, `sandstorm`, and `prankster`). A Pokédex type-effectiveness display must include only actual type-vs-type entries, not these special keys.

## Implementation implications for the Pokédex

1. Use stable type identifiers, never localized names, as data keys.
2. Build defensive effectiveness from the observed Pokémon's actual one or two types.
3. Keep immunity separate from the additive weakness/resistance stages.
4. Display the result as damage received: 0×, ¼×, ½×, 1×, 2×, or 4×.
5. Keep offensive effectiveness (what the Pokémon's own types deal when attacking) as a separate view/calculation.
6. Do not infer a form's typing from another form; use the actual observed form's types.

## Verification status

- [x] Cobblemon 1.7.3 runtime JAR identified in the workflow.
- [x] Bundled Showdown archive extracted.
- [x] Showdown version metadata verified as 16.
- [x] Default type chart located and inspected.
- [x] Dual-type stage summation and separate immunity check verified in bundled `sim/dex.js`.
- [x] Confirm the exact Cobblemon-side API/path used at runtime to obtain a Pokémon's current form typings from the official 1.7.3 Fabric artifact bytecode.


## Cobblemon Pokémon typing API (1.7.3 official artifact bytecode verified)

The 1.7.3 source mirror exposes the runtime access path needed by the Pokédex:

- `Pokemon.types` delegates directly to `pokemon.form.types`.
- `Pokemon.primaryType` and `Pokemon.secondaryType` likewise delegate to the current `form`.
- `FormData.types` returns the form's primary type and, when present, secondary type.
- `FormData.primaryType` falls back to the species primary type when the form does not override it.
- `FormData.secondaryType` falls back to the species secondary type only when both form-specific type overrides are absent. This preserves the intended distinction between inheriting the base typing and explicitly defining a form typing.
- `ElementalType` implements `ShowdownIdentifiable`; official 1.7.3 bytecode confirms both `getShowdownId(): String` and `showdownId(): String`. The former exposes the backing `showdownId` field; the latter implements the interface. Both provide the stable identifier independent of translated display text.

### Implementation rule

For an actual Pokémon instance, read `pokemon.types` (or `pokemon.form.types`), not `pokemon.species.types`. The species-level list can be wrong for a regional or special form. Convert each returned `ElementalType` through `showdownId()` for lookup in the bundled Showdown chart. Use `displayName` only for UI presentation.

For scanned entities represented as `PokedexEntityData` rather than a live `Pokemon`, inspect its exact 1.7.3 type/form access path before choosing an adapter; do not fabricate a Pokémon instance or silently fall back to base species typing.

### Verification status

- [x] Source mirror shows `Pokemon.types -> form.types`.
- [x] Source mirror shows form-aware type fallback behavior.
- [x] Source mirror shows `ElementalType` implements `ShowdownIdentifiable`.
- [x] Official 1.7.3 Fabric artifact bytecode exposes `Pokemon.getPrimaryType()`, `Pokemon.getSecondaryType()`, and `Pokemon.getTypes()`.
- [x] Official bytecode exposes the same three getters on `FormData`.
- [x] `FormData.getTypes()` bytecode constructs a one- or two-element list from its own resolved getters, preserving form overrides.
- [x] `FormData.getPrimaryType()` falls back to `Species.getPrimaryType()` only when the form override is null.
- [x] `FormData.getSecondaryType()` falls back to the species secondary type only when both form-specific primary and secondary overrides are null.
- [x] The targeted diagnostic workflow completed successfully and its `Build mod` step passed (run 49596665218).
- [x] The follow-up targeted diagnostic completed successfully (run 49598794334); official bytecode confirms `ElementalType.getShowdownId()` and `ElementalType.showdownId()`.
- [x] Inspect the exact `ElementalType` identifier getter in the official artifact before finalizing the type-key adapter.


## First isolated calculator implementation

The feature branch now includes:

- Runtime resource: `src/main/resources/data/cobblemon_full_pokedex_scan/type-effectiveness.json`.
- The resource stores the 18 standard Cobblemon type IDs in a fixed order and one 18-value `damageTaken` row per defending type. Row positions correspond to the `types` array; values are copied from the default Showdown 16 chart. The Showdown-only `Stellar` entry is intentionally not included in this standard Cobblemon type matrix.
- `TypeEffectivenessCalculator.calculateDamageReceived(attackingTypeId, defendingTypeIds)` accepts the stable type IDs from the actual Pokémon/form. It returns an explicit multiplier enum and display label.
- Invalid, duplicate, empty, or over-two-type inputs fail loudly rather than silently displaying a neutral multiplier.
- Immunity is checked before stage addition; stage conversion supports exactly 0×, ¼×, ½×, 1×, 2×, and 4×.

Automated JUnit coverage currently includes Charizard (Fire/Flying), Alolan Ninetales (Ice/Fairy), combined dual-type stages, an immunity-plus-weakness case, and invalid inputs. This calculator is intentionally not yet connected to the Cobblemon scan flow or UI.
