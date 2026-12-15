# Mega Evolution compatibility

## Current target

- Minecraft 1.21.1
- Fabric
- Cobblemon 1.7.3
- Optional add-on: Cobblemon: Mega Showdown. Its Fabric project has builds targeting Cobblemon 1.7.3.

## Pokédex identity rule

A Mega Evolution is not a new Pokémon species and must not create a second caught-history entry. Mega Charizard X and Mega Charizard Y remain registered under Charizard's species identity.

Mega Evolution is a battle transformation, not a separate permanent Pokédex capture. The original Pokémon's caught state and research progress remain unchanged when the battle form changes or reverts.

## Findings from Mega Showdown source

The inspected Mega Showdown implementation:

- Subscribes to Cobblemon's `CobblemonEvents.MEGA_EVOLUTION`.
- Handles the event using `event.getPokemon().getEntity().getPokemon()`.
- Applies the transformation through `Effect.applyEffectsBattle(...)`.
- Applies aspects/properties through `AspectUtils.applyAspects` and `AspectUtils.applyProperties`.
- Stores battle-revert data and applies it when the battle transformation ends.
- Defines `mega_evolution` as an aspect feature, with choices such as `mega`, `mega_x`, and `mega_y`.
- Uses the original Pokémon species as its species identity; the Mega aspect is additional form state, not a new species record.

This means the add-on does not require a separate Pokédex species identity or a duplicate caught entry.

## Type effectiveness rule

Battle calculations must use the Pokémon's currently active form/types, not a localized display name or a hardcoded Mega lookup table.

Cobblemon 1.7.3 exposes a Pokémon's active types through its form-backed `Pokemon.types` API. Mega Showdown applies its transformation through Pokémon aspects. The integration point to verify in an in-game integration test is that the active form's type overrides are reflected by `Pokemon.types` while the Mega aspect is active and that the original types return after reversion.

Do not yet claim that every Mega Showdown datapack entry has been verified for correct type overrides. The source path for applying aspects is confirmed; the live runtime result still needs an integration test.

## Compatibility boundary

The base Pokédex mod must work without Mega Showdown installed. No hard dependency on Mega Showdown classes, event types, or persistent-data keys should be introduced.

If optional-addon integration is later needed, prefer Cobblemon's public battle/form APIs and runtime form data. Avoid directly depending on Mega Showdown's private `is_mega` persistent-data key.

## Required future tests

1. Mega Charizard X and Y do not create separate caught species entries.
2. Mega activation/reversion does not erase or duplicate scan/caught progress.
3. Type effectiveness uses the active Mega form's actual types during battle.
4. The same Pokémon returns to its original form/types after the battle transformation ends.
5. The base mod remains functional when Mega Showdown is not installed.
