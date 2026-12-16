# Form-aware Pokémon type adapter

## Purpose

The type chart calculator accepts stable Showdown type IDs. This adapter is the boundary between live Cobblemon Pokémon data and that calculator.

## Cobblemon API choice

For a live Pokémon, the adapter reads `Pokemon.getTypes()`. In Cobblemon 1.7.3 this is the form-backed type collection, so regional and special form overrides are respected. Do not read `Pokemon.getSpecies().getTypes()` for battle or Pokédex calculations: species-level typing can be incorrect for the active form.

Each `ElementalType` is converted through its stable `getShowdownId()` identifier. Do not use translated display text as a key.

## Adapter behavior

`PokemonTypeAdapter.getTypeIds(Pokemon)`:

- Requires a real Pokémon and a non-empty active type collection.
- Accepts one or two types only.
- Rejects null types, blank IDs, and duplicate types rather than silently calculating an incorrect result.
- Returns an immutable list of stable IDs.

`calculateDamageReceived(attackingTypeId, defendingPokemon)` calculates one attacking type against the defending Pokémon's active form types.

`calculateOffensiveEffectiveness(attackingPokemon, defendingPokemon)` calculates each attacking Pokémon type independently against the target's active form types. It does not multiply the attacker's two types together; each type represents a separate possible attack type.

## Direction and terminology

The underlying calculator's first argument is always the attacking type and its second argument is always the defending type set.

- Defensive view: for each incoming attack type, calculate damage received by the Pokémon being inspected.
- Offensive view: for each of the inspected Pokémon's own types, calculate its effectiveness against the selected target.

Keep these views separate in the eventual UI. A defensive weakness is not the same thing as the Pokémon's offensive strength.

## Mega Evolution boundary

This adapter intentionally reads the Pokémon's active form types, rather than hardcoding Mega species or Mega Showdown identifiers. This is the correct API boundary if an optional battle transformation changes the active form typing. In-game Mega activation and reversion still require runtime integration verification; this adapter alone does not establish that every Mega Showdown data entry updates Cobblemon's active type collection.

## Verification status

- [x] Adapter implemented against Cobblemon's form-backed `Pokemon.getTypes()` API.
- [x] Stable type identifiers used for chart lookup.
- [x] Defensive and offensive directions exposed separately.
- [x] Calculator tests cover both attack directions and dual-type behavior.
- [ ] CI compilation/test run for this adapter.
- [ ] Live in-game verification with regional forms.
- [ ] Live in-game verification during Mega Evolution and after reversion.
