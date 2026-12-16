# UUID-keyed player progress storage

## File layout

The storage root is the server world's save root supplied to `PlayerProgressStorage`. Files are written under:

`data/cobblemon_full_pokedex_scan/players/<player-uuid>.json`

Each player has an independent file. The Pokédex item is not used as a storage key and does not carry the progress.

**Progress is scoped to the world save, not globally to the player UUID.** The same UUID therefore has a separate file in each world/save: entering another world starts with empty progress there, while returning to the original world restores its own saved progress. Dimensions belonging to the same world share that world's repository and progress.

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

## Server lifecycle integration

`PlayerProgressService` now creates one repository per running `MinecraftServer`, rooted at that world's save path. It registers Fabric callbacks to:

- Create the repository when the server starts.
- Load a player's UUID record when they join.
- Save and unload that player's record when they disconnect.
- Retry dirty records every 6,000 server ticks (approximately five minutes at 20 TPS).
- Attempt to save all dirty records during server shutdown.
- Release the in-memory repository when the server has stopped.

Load or save failures are logged. A malformed or unsupported player file is not replaced with empty progress. A failed save remains dirty in the repository so later autosave/shutdown attempts can retry it.

The service is server-thread-confined and world-specific. The scan event handler is not yet wired to mutate this repository, and native catch/player-trade event handlers are still pending. Therefore, lifecycle persistence is integrated, but gameplay discoveries are not yet being written into it.
