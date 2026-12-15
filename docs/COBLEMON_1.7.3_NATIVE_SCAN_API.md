# Cobblemon 1.7.3 — Native Pokémon scan API

## Verification source

This note is based on the Cobblemon 1.7.3 runtime artifact used by the diagnostic workflow, not on a newer upstream source tree. The extracted bytecode report is from workflow run `49594116237`, diagnostic branch commit `f6b9396314cbfe7afc49808e9e95180f855a520b`.

## Confirmed API

The 1.7.3 artifact contains:

- `com.cobblemon.mod.common.api.events.CobblemonEvents.POKEMON_SCANNED`
- `com.cobblemon.mod.common.api.events.pokedex.scanning.PokemonScannedEvent`
- `com.cobblemon.mod.common.pokedex.scanner.PokedexEntityData`
- `com.cobblemon.mod.common.pokedex.scanner.ScannableEntity`

Verified event accessors:

- `PokemonScannedEvent.getPlayer(): ServerPlayerEntity`
- `PokemonScannedEvent.getScannedPokemonEntityData(): PokedexEntityData`
- `PokemonScannedEvent.getScannedEntity(): ScannableEntity`
- `PokemonScannedEvent.isOwned(): boolean`

Verified `PokedexEntityData` accessors:

- `getPokemon(): Pokemon`
- `getDisguise(): DisguiseData`
- `getApparentSpecies(): Species`
- `getApparentForm(): FormData`

The `ScannableEntity` interface is invoked by the native scanner through `resolvePokemonScan(): PokedexEntityData`. The bytecode report confirms that return type and invocation. Its full interface declaration was not included in the extracted signature listing, so no additional methods are assumed here.

## Native scanner behavior confirmed from bytecode

The native scanner's server-side flow:

1. Resolves the target entity as `ScannableEntity`.
2. Calls `resolvePokemonScan()`; if it returns null, the flow stops.
3. Retrieves the scanning player's native Pokédex manager.
4. If the scanned Pokémon entity is owned by the scanning player, calls native `PokedexManager.catch(Pokemon)`.
5. Otherwise, calls native `PokedexManager.encounter(PokedexEntityData)`.
6. Emits `CobblemonEvents.POKEMON_SCANNED` with the player, resolved `PokedexEntityData`, and scanned entity.
7. Continues the native scan feedback flow.

The event is emitted after Cobblemon has already applied its own catch/encounter behavior. The add-on must not call those native methods again and must not use native encounter progress as its own scan state. The event is emitted on the successful completion path when `resolvePokemonScan()` returns non-null; the scanner's `getNewInformation(...)` result is used for feedback and is not a guard that suppresses the event.

## Event subscription and current listener

The Java interop subscription shape used by the implementation is:

```java
CobblemonEvents.POKEMON_SCANNED.subscribe(
    Priority.NORMAL,
    PokemonScanEventHandler::onPokemonScanned
);
```

The callback returns `kotlin.Unit.INSTANCE`, matching Cobblemon's Kotlin reactive observable API. The listener is registered from the Fabric common initializer.

The current listener validates the event, derives the apparent species/form key, and records it through the UUID-keyed player progress repository. It immediately attempts to save the changed record. If persistence fails, the repository retains the UUID as dirty so the periodic autosave or shutdown path can retry. The listener does not write Cobblemon's native Pokédex data.

## Integration rules for Full Pokedex Scan

- Subscribe to `CobblemonEvents.POKEMON_SCANNED` on the server side.
- Use `event.getPlayer()` as the owner of the add-on progress update. Never infer the player from the scanned Pokémon.
- Read `event.getScannedPokemonEntityData()` and its `getPokemon()` for the underlying Pokémon data.
- For the species/form that the native Pokédex presents for this scan, use `getApparentSpecies()` and `getApparentForm()`. These accessors fall back to the Pokémon's actual species/form when disguise data does not provide an override. This avoids revealing a disguised Pokémon's hidden identity merely because the add-on records the scan.
- Treat `event.isOwned()` as an ownership check only. Its bytecode compares the Pokémon's owner UUID with the scanning player's UUID. It is **not** a check of the player's historical caught record.
- The add-on's own persistent caught history must still be checked before creating scan progress. If that exact species/form is already caught in the add-on's history, scanning must be a no-op, including when the Pokémon is currently unowned or has been released.
- A non-owned scan can be recorded as scanned only if the add-on's own caught history does not already contain that exact species/form.
- Do not modify Cobblemon's native CAUGHT flag, caught counters, filters, or Pokédex manager state.
- Do not assume that the scan event proves the entity was wild; owned Pokémon can also pass through this scanner event, and the event exposes that fact via `isOwned()`.

## Still to verify before progress writes

- Whether all target entity implementations that should be scannable implement `ScannableEntity` in the same way.
- Runtime behavior for disguise-based species/form presentation.
- In-game test that the add-on records only the scanning player and persists the scan independently from the native Pokédex item.
- Runtime behavior for disguise-based species/form presentation.

Progress persistence is now connected to the listener. Pokédex UI mutation is not implemented yet.


## Stable species/form identity verified against the 1.7.3 artifact

The same runtime artifact's bytecode signatures confirm:

- `Species.getResourceIdentifier(): net.minecraft.util.Identifier`
- `FormData.getName(): java.lang.String`
- `PokedexEntityData.getApparentSpecies(): Species`
- `PokedexEntityData.getApparentForm(): FormData`

The first two are the identity fields used by `PokemonResearchKey`:

- `speciesId`: `Species.getResourceIdentifier().toString()`, including its namespace.
- `formId`: `FormData.getName()`, the raw internal form data name, not `getTranslatedName()` or any display label.

The key is a two-field value object, not a concatenated string, so species and form boundaries remain unambiguous. Blank IDs are rejected rather than silently folded into a default entry. The factory reads the apparent species/form from `PokedexEntityData` to respect the identity Cobblemon exposes for the scan, including disguise behavior.

The current event listener resolves this key, records the scan for the event's player UUID, and attempts an immediate save. The repository keeps failed writes pending for retry. This confirms source/compile integration only; a live in-game scan test is still required.
