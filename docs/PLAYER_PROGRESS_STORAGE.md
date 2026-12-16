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

The repository is server-thread-confined. Each running `MinecraftServer` owns a repository rooted at that server's world save path, so separate world saves cannot share progress accidentally.

## Server lifecycle and gameplay integration

`PlayerProgressService` registers Fabric callbacks to:

- Create the repository when the server starts.
- Load a player's UUID record when they join.
- Save and unload that player's record when they disconnect.
- Retry dirty records every 6,000 server ticks (approximately five minutes at 20 TPS).
- Attempt to save all dirty records during server shutdown.
- Release the in-memory repository when the server has stopped.

The gameplay handlers record progress in the same repository:

- Successful wild-Pokémon scans add the exact apparent species/form to that player's scanned history.
- Successful captures add the actual species/form to caught history.
- Completed native player-to-player trades add the received Pokémon to the recipient's caught history. The previous owner's historical caught record is retained, and scan history is not transferred.
- Scanning an already-caught entry is a no-op; caught and scanned records remain separate.

After scan, capture, or trade updates, the server attempts an immediate save and sends the player's own progress snapshot to that player only. A failed write leaves the record dirty for retry; the in-memory server state remains authoritative. Client snapshots are cleared on disconnect.

Load or save failures are logged. A malformed or unsupported player file is not silently replaced with empty progress. A failed save remains dirty in the repository so later autosave/shutdown attempts can retry it.

## Verification boundaries

Automated tests cover the progress model, storage/repository behavior, world isolation for the same UUID, and the scan/caught state distinctions. GitHub Actions also compiles the common and client sources and runs the unit tests.

These checks do not replace an in-game multiplayer test. Runtime verification is still needed for real Cobblemon scan/capture/trade event delivery, client synchronization timing, and GUI behavior with different species/forms.
