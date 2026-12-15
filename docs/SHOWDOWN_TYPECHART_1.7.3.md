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
- [ ] Confirm the exact Cobblemon-side API/path used at runtime to obtain a Pokémon's current form typings before wiring the UI to it.
