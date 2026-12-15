# Cobblemon 1.7.3 — Showdown type chart inspection

## Verified artifact

- Target: Cobblemon 1.7.3, Minecraft 1.21.1, Fabric, Java 21.
- Bundled metadata: `data/cobblemon/showdown.json` reports `showdownVersion: "16"`.
- Runtime artifact inspected: the remapped Cobblemon 1.7.3 JAR resolved by the diagnostic workflow.
- Bundled resource: `data/cobblemon/showdown.zip`.
- Extracted authoritative chart: `data/typechart.js`.
- Source map: `data/typechart.js.map`, whose `sourcesContent` contains the original TypeScript source `../../../data/typechart.ts`.
- GitHub Actions run: [#49594116237](https://github.com/joseapo/Cobblemon-Full-Pokedex-Scan/actions/runs/49594116237).
- Diagnostic artifact: `cobblemon-1.7.3-showdown-data` (artifact ID `16904859673`).

## Data shape and direction

The chart is keyed by the defending type. Each entry's `damageTaken` object is keyed by the attacking move type. Therefore, for example, the entry `flying.damageTaken.Ground` describes a Ground-type attack hitting a Flying-type defender.

The chart contains 19 type keys: Bug, Dark, Dragon, Electric, Fairy, Fighting, Fire, Flying, Ghost, Grass, Ground, Ice, Normal, Poison, Psychic, Rock, Steel, Stellar, and Water.

## Type effectiveness codes

For type-name keys in `damageTaken`:

| Code | Meaning | Multiplier |
|---:|---|---:|
| 0 | Normal effectiveness | 1x |
| 1 | Weakness | 2x |
| 2 | Resistance | 1/2x |
| 3 | Immunity | 0x |

Cross-checks directly visible in the bundled chart:
- `normal.damageTaken.Ghost = 3` and `flying.damageTaken.Ground = 3` (immunities).
- `bug.damageTaken.Fire = 1` (weakness).
- `bug.damageTaken.Fighting = 2` (resistance).
- `bug.damageTaken.Water = 0` (neutral).

## Important parsing rule

Do not treat every `damageTaken` key as a Pokémon type. The same object also contains battle-condition keys such as `brn`, `par`, `psn`, `tox`, `sandstorm`, `hail`, `frz`, `powder`, `trapped`, and `prankster`. A Pokédex type-effectiveness reader must filter against the supported type identifiers and ignore those condition/ability keys.

## Generation overlay and Stellar

The archive also contains `data/mods/gen9dlc1/typechart.js`. Its only type-chart entry is:

```js
stellar: {
  inherit: true,
  isNonstandard: "Future"
}
```

The base chart includes Stellar with neutral incoming effectiveness values, but the Gen 9 DLC1 overlay marks Stellar as nonstandard/future. Do not expose Stellar as an ordinary playable Cobblemon type merely because it exists in the bundled generic Showdown data. Confirm Cobblemon's own supported type registry before including it in the in-game Pokédex.

## Implementation implications

1. Keep the chart's direction explicit: attacking type → defending Pokémon type.
2. For dual-type defenders, combine the two per-type multipliers multiplicatively (unless a separate Cobblemon battle mechanic overrides the ordinary chart).
3. Represent immunity as 0x, quarter damage as 1/4x, half damage as 1/2x, normal as 1x, double as 2x, and quadruple as 4x.
4. Keep defensive incoming effectiveness separate from the offensive effectiveness of a Pokémon's own type(s).
5. Treat this bundled chart as a verified data source, but verify the exact Cobblemon runtime type registry and battle integration before shipping a parser or claiming complete runtime parity.

## Verification status

- The Cobblemon 1.7.3 project build in the diagnostic workflow completed successfully.
- The extraction step completed and uploaded the Showdown data artifact.
- At the time this note was written, the subsequent bytecode-inspection step was still running. Runtime integration details are therefore not yet confirmed.
