# Per-player Pokédex progress model

## Identity

Each entry is identified by `PokemonResearchKey`:

- Species: namespaced Cobblemon resource identifier.
- Form: raw internal `FormData.name` value.
- Display names and translated strings are never persisted as keys.

A player's progress is selected by their Minecraft player UUID in the future storage manager. This value object represents only that player's progress; it does not contain or derive identity from a Pokédex item.

## Independent states

`PlayerPokedexProgress` holds two immutable sets:

- `scannedEntries`: species/forms learned through scanning.
- `caughtEntries`: species/forms historically caught or received in a completed player-to-player trade.

The displayed state is derived with caught taking precedence:

| Scanned | Caught | Display state |
|---|---|---|
| No | No | Unknown |
| Yes | No | Scanned |
| No | Yes | Caught |
| Yes | Yes | Caught |

A caught entry is fully revealed even if it has no scan record. If a player scanned an entry and later caught it, the scan history is retained; caught history does not erase scan history.

## Transition rules

- `recordScan(key)`: add to scanned only if the exact key is not already caught.
- Scanning an already caught entry is a no-op.
- Repeated scans are idempotent.
- `recordCaught(key)`: add to caught without removing scanned history.
- Repeated catch/received-trade registrations are idempotent.
- No removal operation exists in this model: trading or releasing a Pokémon must not erase historical caught progress.
- The model is immutable and defensively copies its input sets.

## Current implementation boundary

This is a pure in-memory domain model with unit tests. It is not yet connected to a UUID-keyed player repository, disk persistence, native Cobblemon caught callbacks, or the scan listener. Those are subsequent steps. No claim of persistent progress or multiplayer synchronization is made yet.
