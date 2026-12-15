# Mega Evolution compatibility

## Current target

- Minecraft 1.21.1
- Fabric
- Cobblemon 1.7.3
- Optional add-on: Cobblemon: Mega Showdown (a Fabric release explicitly lists Cobblemon 1.7.3 compatibility).

## Pokédex identity rule

A Mega Evolution is not a new Pokémon species and must not create a second caught-history entry. Mega Charizard X and Mega Charizard Y remain registered under Charizard's species identity.

Mega Evolution is treated as a temporary battle transformation, not as a separate permanent Pokédex capture. The original Pokémon's caught state and research progress remain unchanged when the battle form changes or reverts.

## Type effectiveness rule

Battle calculations must use the Pokémon's currently active battle form/types when those are exposed by Cobblemon or the installed add-on. This is separate from the stable species identity used for caught history and research keys.

Do not infer the active Mega form from localized display names. Use stable species/form/aspect identifiers and the actual active form data.

## Compatibility boundary

Cobblemon: Mega Showdown publishes Fabric builds for Minecraft 1.21.1 / Cobblemon 1.7.3. This confirms that Mega Evolution is a realistic optional-addon scenario for the target environment.

The exact 1.7.3 add-on implementation (how it applies/reverts Mega aspects and exposes active battle types) has not yet been inspected at bytecode/source level. Therefore no add-on-specific event hook, aspect key, or form lookup is assumed here.

## Required future tests

1. Mega Charizard X and Y do not create separate caught species entries.
2. Mega activation/reversion does not erase or duplicate scan/caught progress.
3. Type effectiveness uses the active Mega form's actual types during battle.
4. The same Pokémon returns to its original form/types after the battle transformation ends.
5. The base mod remains functional when Mega Showdown is not installed.
