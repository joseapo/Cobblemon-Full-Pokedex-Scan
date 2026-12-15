# Implementation plan

## Fixed target

- Minecraft 1.21.1
- Fabric
- Cobblemon 1.7.3
- Java 21

## Desired player experience

1. A player scans a wild Pokémon with the Cobblemon Pokédex.
2. The scanned species/form gets the complete Pokédex information available for it (for example its description, moves and drops where those data are exposed by the installed Cobblemon version).
3. This does not mark the Pokémon as captured.
4. Scanning a legendary or mythical Pokémon follows the same rule; capture is not required.
5. No unrelated species or forms are unlocked as a side effect.

## Data integrity rules

- Treat Pokédex seen/encountered progress and caught/obtained progress as separate states.
- Use the scan/encounter path for scan knowledge. Do not call the capture/obtain path from scan handling.
- Preserve existing player data and ordinary capture behavior.
- Avoid globally completing the Pokédex or changing catch statistics.

## Implementation investigation

Cobblemon's 1.7.0 changelog documents PokedexManager.obtain as the Java-friendly replacement for .catch. The project must therefore be careful not to invoke obtain when handling a scan. The Cobblemon 1.7.x API and bytecode will be checked against the exact 1.7.3 Fabric artifact before choosing the hook and record-update method.

## Verified technical leads

- Cobblemon exposes the `pokemon_scanned` Molang callback (documented in the 1.7.0 changelog).
- The Pokédex manager has distinct encounter paths for `Pokemon` and `PokedexEntityData`; a third-party Cobblemon mod demonstrates Mixin injection into both `PokedexManager.encounter(...)` overloads.
- The Pokédex API distinguishes `see(...)` from `catch(...)`; the Java-facing capture method was renamed to `obtain` in 1.7.0. The implementation must use only the seen/encounter path when handling a scan.
- These are verified investigation leads, not yet a completed implementation. Exact 1.7.3 method signatures and the supported way to mark all information fields complete still need validation against the target artifact.

## Acceptance tests

- Scan an ordinary wild Pokémon that has never been seen: its intended entry becomes fully readable.
- Verify the same Pokémon remains not caught and the caught count does not increase.
- Scan a legendary/mythical Pokémon without catching it: its entry becomes readable and remains not caught.
- Scan a Pokémon with multiple forms: only the scanned species/form is changed.
- Capture a Pokémon normally: Cobblemon's regular caught/obtained behavior still works.
- Rejoin the world and verify the scan knowledge persists.

## Current status

Foundation and API verification. No gameplay implementation is claimed yet.
