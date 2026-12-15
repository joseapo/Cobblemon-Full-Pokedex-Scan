# UUID-keyed player progress storage

## File layout

The storage root is the server world's save root supplied to `PlayerProgressStorage`. Files are written under:

`data/cobblemon_full_pokedex_scan/players/<player-uuid>.json`

Each player has an independent file. The Pokédex item is not used as a storage key and does not carry the progress.

## Version 1 JSON structure

Each file stores:

- `schemaVersion`: integer format version (currently 1).
- `playerUuid`: UUID that must match the filename/requested player.
- `scannedEntries`: array of `speciesId` + `formId` objects.
- `caughtEntries`: separate array with the same key shape.

Species and form values are stable technical identifiers; translated display strings are not persisted.

## Write safety

- Create the player directory if absent.
- Serialize to a temporary file in the same directory.
- Write the full byte buffer and force file contents to storage.
- Replace the destination with an atomic move when supported by the filesystem.
- Fall back to a regular replace only when atomic moves are unsupported.
- Remove temporary files in a finally block.

## Loading and recovery boundary

A missing player file means a new, empty progress record. Unsupported schema versions, malformed JSON, invalid identifiers, or a UUID mismatch raise an error. The loader does not silently replace a damaged or newer-version file with empty data.

Automatic quarantine, backup recovery, and schema migrations are not implemented yet; they must be designed before the format evolves.

## UUID repository

`PlayerProgressRepository` lazily loads one immutable progress object per UUID, tracks dirty UUIDs, and saves only changed players. A UUID is removed from the dirty set only after its write succeeds. Failed writes therefore remain pending for retry. `saveAll()` attempts every dirty player and reports combined failures.

The repository is deliberately server-thread-confined at this stage. Server lifecycle registration, periodic retry/autosave, join/disconnect integration, and event-driven scan/catch updates are the next integration layer. Until that layer is connected, these classes are persistence infrastructure and do not yet make gameplay progress persist automatically.
