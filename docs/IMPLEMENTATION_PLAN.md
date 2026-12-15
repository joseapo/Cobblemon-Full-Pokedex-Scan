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
- Use the scan callback for scan-specific behavior. Do not call the capture/obtain path from scan handling.
- Preserve existing player data and ordinary capture behavior.
- Avoid globally completing the Pokédex or changing catch statistics.

## Implementation investigation

Cobblemon's 1.7.0 changelog documents `PokedexManager.obtain` as the Java-friendly replacement for `.catch`. The project must therefore be careful not to invoke `obtain` when handling a scan.

The official Molang Pokédex documentation distinguishes `has_seen(species, form)` from `has_caught(species, form)`, and describes `see(pokemon)` and `catch(pokemon)` as separate operations. It also documents `get_species_record(species)`, which returns a query structure for accessing and modifying a species dex record.

## Verified technical leads

- Cobblemon 1.7.0+ provides a `pokemon_scanned` Molang callback. This is a real scan-specific callback, not merely a guessed Java event name.
- The 1.7.0 changelog states that Molang callbacks are registered as data resources and that callback context properties are available through `q.` as well as `c.`.
- The Pokédex manager has distinct encounter paths for `Pokemon` and `PokedexEntityData`; a third-party Cobblemon mod demonstrates Mixin injection into both `PokedexManager.encounter(...)` overloads.
- The Pokédex API distinguishes seen from caught state, and the Java-facing capture method was renamed to `obtain` in 1.7.0.
- The Pokédex documentation exposes `get_species_record(species)` as a way to access and modify a species dex record.

These findings make a datapack/Molang-first prototype worth investigating before writing a Java Mixin. The official Pokédex guide explicitly says that scanning displays minimal information and hides most information, confirming that the desired change must go beyond ordinary scan registration. The official 1.7.3 Fabric release is available for Minecraft 1.21.1 and Java 21 is the target runtime. However, the exact callback payload and the exact record methods/fields that control full information are not yet verified against the 1.7.3 artifact. We must not assume that firing `pokemon_scanned` or marking a species seen automatically reveals moves, drops, and every other information panel.

## Version verification

- Confirmed the target release exists: Cobblemon 1.7.3 for Fabric, Minecraft 1.21.1 (Modrinth version ID `kF7CvxTo`, Maven coordinate `maven.modrinth:MdwFAVRL:kF7CvxTo`).
- The official 1.7.3 release notes list no Pokédex API changes; the relevant Pokédex and callback features were introduced in 1.7.0.
- The public Molang Pokédex reference documents separate `has_seen` and `has_caught` queries, plus `see(pokemon)` and `catch(pokemon)` operations. It documents `get_species_record(species)` as a record query, but the accessible page does not enumerate the record's writable members.

## Next technical questions

1. What exact values are available in the `pokemon_scanned` callback context in Cobblemon 1.7.3 (especially the player and scanned Pokémon/species/form)?
2. Which `SpeciesDexRecord` fields or methods control each Pokédex information section?
3. Can the callback safely update only the scanned form's record, while leaving caught state unchanged?
4. Is a datapack callback sufficient, or is a small Fabric sidemod required for record manipulation?

## Acceptance tests

- Scan an ordinary wild Pokémon that has never been seen: its intended entry becomes fully readable.
- Verify the same Pokémon remains not caught and the caught count does not increase.
- Scan a legendary/mythical Pokémon without catching it: its entry becomes readable and remains not caught.
- Scan a Pokémon with multiple forms: only the scanned species/form is changed.
- Capture a Pokémon normally: Cobblemon's regular caught/obtained behavior still works.
- Rejoin the world and verify the scan knowledge persists.

## Current status

Foundation and API verification. No gameplay implementation is claimed yet.


## Scan-event investigation update

- The Cobblemon 1.7.0 changelog confirms a native MoLang callback named `pokemon_scanned`; the 1.7.3 changelog does not list a change to this callback.
- Cobblemon's MoLang callback system exposes event context through the `q` namespace (1.7.0 changelog). The player MoLang reference documents `q.player.pokedex()`, which can provide the player's Pokédex manager in player context.
- The public Pokédex MoLang reference documents `get_species_record(species)`, but does not enumerate writable members or methods of `SpeciesDexRecord`. It therefore does not yet prove that a callback can elevate the information level used by the Pokédex UI.
- A community KubeJS bridge exposes a `pokemonScanned` event with player/species/form fields, but its README currently targets Cobblemon 1.8.0+ on NeoForge; its Fabric module is explicitly a compile-only stub. It is not a usable dependency for our Cobblemon 1.7.3 Fabric target. Treat it only as corroboration that the scanner event carries useful metadata, not as a solution.
- A third-party bytecode/API reference for Cobblemon 1.8.4 reports the native `PokemonScannedEvent` payload as `player`, `scannedPokemonEntityData`, `scannedEntity`, and `context`. This is a later version and must not be assumed to match 1.7.3 without checking the exact 1.7.3 artifact.

### Current implementation decision

Do not add KubeJS as a dependency and do not write a datapack that calls `see()` or `catch()` as a shortcut. The next required proof is the exact 1.7.3 Fabric artifact's `SpeciesDexRecord` API and the Pokédex GUI's conditions for showing hidden sections. If record mutation alone can unlock those sections without setting caught/owned knowledge, prefer the smallest native MoLang/datapack or Fabric integration that does so. Otherwise implement a narrowly scoped Fabric-side hook with per-player, per-species/form persistence and tests proving caught state is unchanged.


## 1.7.3 source-level investigation (community source mirror; verify against official artifact before release)

A publicly accessible source mirror labeled Cobblemon 1.7.3 exposes the relevant Kotlin implementation. It is useful for source-level investigation, but it is not the official upstream repository; treat it as a strong lead and verify all signatures/behavior against the exact Modrinth Fabric artifact before compiling or shipping.

### Confirmed scanner flow in the 1.7.3 source mirror

- `FinishScanningHandler.handle(...)` resolves the scanned entity into `PokedexEntityData`.
- It calculates `newInformation` before updating the record.
- For a Pokémon owned by the scanning player, it calls `dex.catch(...)` (deprecated alias for `obtain`); for other scanned entities it calls `dex.encounter(pokedexEntityData)`.
- It then posts `POKEMON_SCANNED` with `PokemonScannedEvent(player, pokedexEntityData, scannableEntity)`.
- Therefore the native scan callback/event happens **after** Cobblemon has already recorded the ordinary encounter (or owned Pokémon as caught). Our hook must not add another capture operation.
- The event object exposes `player`, `scannedPokemonEntityData`, `scannedEntity`, `isOwned`, and a Molang context map with `player`, `pokemon`, `disguise`, `entity`, and `is_owned`.

### Confirmed Pokédex record model in the 1.7.3 source mirror

- `PokedexManager.encounter(PokedexEntityData)` gets/creates the species record and the apparent form record, then calls `encountered(...)`.
- `PokedexManager.obtain(Pokemon)` gets/creates the species and form record, then calls `obtained(...)`; the deprecated `catch(Pokemon)` simply delegates to `obtain`.
- `FormDexRecord` stores genders, seen shiny states, and one `knowledge` value.
- `PokedexEntryProgress` has only three values: `NONE`, `ENCOUNTERED`, and `CAUGHT`. There is no separate built-in “fully researched/scanned” knowledge tier in this record model.
- `FormDexRecord.setKnowledgeProgress(CAUGHT)` would explicitly set the same knowledge level used for caught/obtained progress. **Do not use it** for our feature.
- The record's normal `encountered` method adds encountered knowledge and observed variation information; `obtained` raises knowledge to `CAUGHT`.
- `SpeciesDexRecord` stores a shared species-level aspect set plus per-form records. This matters because writing species-wide aspects could unintentionally reveal information for other forms.
- The scanner's normal wild-Pokémon path calls `encounter`, while the owned-Pokémon path records it as caught. This is existing Cobblemon behavior and must be preserved.

### Design consequence

The built-in record progression alone cannot express “full information revealed by scan, but not caught”: its knowledge enum has no third independent scan/research state. Simply changing a form record to `CAUGHT` would violate the project's central rule. A datapack/Molang callback might still be useful for reading scan context or triggering a custom store, but the source inspected so far does **not** prove it can make the vanilla Pokédex information panels show as fully known without caught progress.

Next inspect the exact Pokédex GUI/data gating and the exact 1.7.3 Fabric artifact. Then choose between (a) a narrowly scoped client/server integration that presents full details for scanned forms while preserving caught status, or (b) a separate persistent research record integrated into the Pokédex UI. Do not write a “set CAUGHT” shortcut.


## Pokédex GUI gating investigation

The Cobblemon 1.7.3 source mirror reveals the key UI restriction:

- The Pokémon portrait/name are rendered when species knowledge is anything other than `NONE`; this means an ordinary scan/encounter can already make the species recognizable in the main Pokédex view.
- The detail tabs are gated separately. `PokedexGUI.updateTabInfoElement()` sets `canDisplay` only when the selected form is present in `clientPokedexData.getCaughtForms(entry)`.
- When `canDisplay` is true, the GUI reads the selected form's existing species data directly: `form.pokedex` for description, `form.abilities` for abilities, `form.height/weight/baseScale` for size, `form.baseStats` and `form.riding` for stats, and `form.drops` for drops.
- When `canDisplay` is false, it falls back to the description placeholder. The tab highlight/selection and tab arrow are also tied to caught-form status.
- The GUI currently has a moves tab constant commented out in this version's update logic; do not promise a moves tab until verified in the target release/UI.

### Architectural implication

This is promising: the game already has the data needed to populate the details, and the primary blocker is a caught-form UI gate. The least invasive conceptual change may be to add a separate persistent “scanned/researched form” flag and let the GUI's detail visibility check accept either (a) caught form or (b) scanned form. The caught icon, caught count, caught filters, and `PokedexEntryProgress.CAUGHT` must continue to depend exclusively on actual caught status.

Important remaining work before coding:
1. Verify these exact source findings against the official Cobblemon 1.7.3 Fabric artifact, not just the public source mirror.
2. Trace `ClientPokedexManager` / sync packets / server save codec to decide where a per-player scanned-form flag belongs and how it is synchronized.
3. Inspect the tab-button enable/disable logic and form selection so scanned-but-not-caught forms can be opened without making unrelated forms visible.
4. Decide whether a Mixin can narrowly alter the GUI's caught-form predicate, or whether a small custom UI patch is more stable.
5. Add tests proving a scanned form reveals description/abilities/size/stats/drops while the caught icon, caught count, and caught query remain false.


## Multiplayer ownership and persistence investigation

The source mirror's 1.7.3 implementation provides a useful architectural confirmation (still verify against the official Fabric artifact):

- Cobblemon's server-side `PokedexManager` implements `InstancedPlayerData` and contains a UUID plus that player's species records.
- Its `CODEC` serializes the UUID and species records for persistence.
- When a species record changes, `onSpeciesRecordUpdated` sends an incremental `SetClientPlayerDataPacket` to the player resolved from that manager's UUID. It does not broadcast the update to every player.
- The client receives a `ClientPokedexManager` and applies full or incremental updates to `CobblemonClient.clientPokedexData`.
- Therefore, the vanilla Pokédex is already player-scoped in this implementation. The multiplayer requirement is not a reason to invent a shared/global Pokédex; our research state must follow the same per-player ownership boundary.
- The existing record codec has no independent research field. Adding research by setting `CAUGHT` remains forbidden.

### Candidate storage approaches (not yet selected)

1. A separate custom per-player `InstancedPlayerData` store, with its own codec and client sync, keyed by species identifier plus form name. This cleanly keeps scan state independent from caught state, but requires verifying how custom store types are registered and persisted.
2. A narrowly scoped extension of Cobblemon's existing species/form records. This may simplify synchronization, but safely extending codec and packet serialization across versions may be more invasive and risks compatibility.

Preferred invariant: every research record is owned by one player UUID, identified by species resource ID and exact form name. A scan by player A must never modify player B's research or caught state. A scan update should sync only to its owner and survive relog/restart.

### New multiplayer acceptance tests

- Player A captures Charmander; Player B does not gain Charmander as caught.
- Player B scans Bulbasaur; Player A does not gain Bulbasaur as scanned.
- Each player's own scans and captures remain visible after relog.
- Repeated scans are idempotent and do not duplicate records.
- No scan event or packet is broadcast as a global/shared progression update.

### Next verification

Inspect the official 1.7.3 Fabric artifact and the player-data store registration/loading lifecycle. In particular, confirm whether custom `PlayerInstancedDataStoreType` registration is supported by add-ons and whether its data is included in the persistent player-data codec. Do not implement a custom store until this lifecycle is proven.


## Player data store lifecycle findings (source mirror; official artifact verification pending)

Further inspection of the same Cobblemon 1.7.3 source mirror shows the underlying per-player store extension pattern:

- `InstancedPlayerData` is explicitly described as data attached to one player and requires a UUID plus `toClientData()`.
- `PlayerInstancedDataStoreManager` supports registering a data factory for a `PlayerInstancedDataStoreType`, retrieving it by player UUID, saving one player's data, syncing registered factories to a player on login, and notifying factories on disconnect.
- `CachedPlayerDataStoreFactory` caches records by UUID, loads through a backend, saves on disconnect, and sends the data only to the player receiving the sync.
- `PlayerInstancedDataStoreType` defines a client decoder, a client apply action, and optionally an incremental apply action.
- Cobblemon's built-in Pokédex backend uses its own codec and NBT/JSON or Mongo backend, illustrating that this system is intended to support distinct player-data stores.

### Important lifecycle caveat

The current source mirror's `PlayerInstancedDataStoreManager.setup(server)` creates periodic save tasks only for the built-in GENERAL and POKEDEX type constants. Cobblemon's startup code then explicitly creates and registers the built-in factories for its selected storage backend. A third-party store cannot be assumed to receive automatic periodic saves merely by calling `setFactory`; we must verify a supported registration route and explicitly handle periodic/final saves or use another persistence route. Also verify whether custom data-type registration and client packet decoding are safe and supported before relying on this internal API.

### Current architectural preference

A separate per-player research store remains conceptually clean because scan state is not capture state. However, do not implement it by casually extending Cobblemon's internal global store registries: the lifecycle and packet dispatch are partly hardcoded. Before coding, compare:
- a dedicated per-player store registered through the official supported API (if available);
- a mod-owned per-player saved-data backend with explicit login sync and disconnect/server-stop persistence;
- a tightly scoped extension of the existing Pokédex record/UI only if it can preserve backward compatibility and not touch caught progress.

No implementation decision is final until the official Cobblemon 1.7.3 Fabric artifact confirms these APIs and their accessibility.


## Persistencia fiable del progreso de escaneo

La investigación de almacenamiento reveló que no basta con asumir que cualquier almacén personalizado recibe guardados periódicos automáticamente. Para evitar el equivalente a perder una partida por no guardar, la implementación debe cumplir estas reglas:

- Un nuevo escaneo debe marcar el registro de investigación como pendiente de persistencia y solicitar su guardado en cuanto el cambio sea aceptado por el servidor.
- El guardado inmediato no debe bloquear innecesariamente el hilo principal del juego. Si la escritura se realiza de forma asíncrona, los datos deben copiarse de forma segura y las escrituras deben conservar su orden para no sobrescribir un estado más reciente con uno antiguo.
- Mantener un guardado periódico como segunda protección, además del guardado al desconectarse el jugador y al detenerse el servidor.
- No depender únicamente del evento de cierre: los cierres inesperados pueden impedir que se ejecute.
- Usar escrituras resistentes a interrupciones cuando el backend lo permita (por ejemplo, escribir un archivo temporal y reemplazar el anterior de forma atómica), y conservar el último guardado válido.
- Si una escritura falla, mantener el registro marcado como pendiente, registrar el error y reintentar de forma controlada. No informar ni asumir que el dato ya quedó persistido cuando el backend no lo confirmó.
- Guardar por UUID del jugador y por especie/forma exacta. Nunca mezclar el progreso de investigación de distintos jugadores.
- Evitar escrituras duplicadas cuando el jugador escanea repetidamente una forma que ya está investigada.

### Criterio de aceptación de persistencia

1. Escanear una forma nueva y comprobar que el backend confirma el guardado sin esperar a cerrar el juego.
2. Desconectarse inmediatamente después del escaneo y volver a entrar: la investigación debe seguir ahí.
3. Reiniciar normalmente el servidor: la investigación debe seguir ahí.
4. Simular o provocar un fallo de escritura: el error debe quedar registrado y el dato debe permanecer pendiente para reintento; no debe desaparecer silenciosamente.
5. Confirmar que los guardados periódicos y de cierre no revierten un estado más reciente.
6. Probar dos jugadores: el guardado de uno nunca debe modificar el registro del otro.

Esta sección define requisitos de diseño; todavía no afirma que exista código de guardado implementado ni que el backend definitivo esté elegido.


## Protección del progreso de los jugadores en multijugador

La prioridad de integridad de datos es proteger el tiempo, los recursos y el progreso que cada persona invierte en un mundo compartido. Una pérdida de investigación o de datos de captura puede afectar una experiencia de juego que varias personas construyeron juntas.

Principios obligatorios:

- Cada jugador conserva su propio progreso por UUID, incluso cuando otros jugadores abandonan el servidor o permanecen desconectados.
- El guardado de investigación nunca modifica ni reemplaza los datos de captura de Cobblemon.
- Una escritura incompleta o fallida nunca debe reemplazar el último estado válido conocido.
- Los cambios confirmados deben escribirse de forma segura y ordenada; una escritura antigua no puede sobrescribir una más reciente.
- Si el almacenamiento falla, conservar el estado pendiente en memoria mientras el servidor siga activo, registrar el error y reintentar sin duplicar ni perder cambios.
- Los fallos de investigación no deben provocar la eliminación, reinicialización o corrupción de los datos existentes de la Pokédex.
- No hacer migraciones destructivas ni sobrescribir archivos desconocidos. Las migraciones futuras deben ser versionadas y conservar una ruta de recuperación.
- Probar cierres normales, desconexiones inmediatas después de escanear, reinicios y fallos de escritura.
- Verificar que un jugador no pueda leer ni modificar el progreso privado de otro mediante paquetes de sincronización o datos compartidos.

### Criterios de aceptación orientados a jugadores

1. Dos o más jugadores pueden investigar y capturar especies distintas sin compartir progreso accidentalmente.
2. Desconectar a un jugador no elimina ni altera los registros de los demás.
3. Un fallo simulado de guardado conserva el último archivo válido y deja el nuevo cambio pendiente de reintento.
4. Una escritura retrasada nunca revierte una investigación más reciente.
5. Tras reiniciar el servidor, cada jugador recupera su investigación y su estado de captura originales.
6. La actualización del mod no reinicia ni convierte datos de captura en investigación, ni al contrario.

Estos requisitos son condiciones de aceptación, no afirmaciones de que el mecanismo ya esté implementado o probado.

## Verificación de la publicación oficial 1.7.3 (15 de diciembre de 2026)

Se localizó la publicación de **Cobblemon 1.7.3 para Fabric** en Modrinth:

- Proyecto: `MdwFAVRL`.
- Versión: `kF7CvxTo`.
- Coordenada Maven publicada: `maven.modrinth:MdwFAVRL:kF7CvxTo`.
- Minecraft: `1.21.1`.
- Loader: Fabric.
- Entornos declarados: cliente y servidor.
- La página de la versión enlaza el código fuente del proyecto oficial en GitLab (`cable-mc/cobblemon`).

Fuentes de publicación:
- https://modrinth.com/mod/cobblemon/version/kF7CvxTo
- https://gitlab.com/cable-mc/cobblemon

**Estado de verificación:** ya está identificada sin ambigüedad la publicación oficial Fabric que corresponde a nuestro objetivo. Sin embargo, en esta sesión no se pudo descargar/inspeccionar el JAR ni confirmar sus firmas de bytecode. Por tanto, los hallazgos de clases y métodos anteriores siguen siendo pistas del espejo de código, no una verificación binaria oficial. No se debe escribir integración contra esas firmas hasta inspeccionar el artefacto o su fuente oficial correspondiente al tag/commit exacto.

La versión de Modrinth confirma compatibilidad declarada con Minecraft 1.21.1 y Fabric, pero por sí sola no demuestra que un addon pueda registrar tipos personalizados en el almacén interno de datos de jugador.

## Identificación exacta del código fuente oficial 1.7.3

La etiqueta oficial de GitLab `1.7.3` apunta al commit `e6fda6137e00cfe6035c863a3736ba30fc236696` (31 de enero de 2026). El directorio Fabric de esa etiqueta está disponible en:
`https://gitlab.com/cable-mc/cobblemon/-/tree/1.7.3/fabric?ref_type=tags`.

Esto mejora la trazabilidad respecto al espejo de GitHub: la siguiente inspección debe hacerse contra esa etiqueta/commit oficial, no contra `master` del espejo. La publicación Fabric de Modrinth está identificada como `kF7CvxTo` (no confundir con la variante NeoForge, cuyo ID es distinto).

La búsqueda web confirmó la etiqueta y el commit, pero todavía no se inspeccionaron los archivos Kotlin de ese árbol ni el JAR binario. Por tanto, la compatibilidad de registro de almacenes personalizados sigue abierta. Referencias:
- https://gitlab.com/cable-mc/cobblemon/-/tags/1.7.3
- https://gitlab.com/cable-mc/cobblemon/-/tree/1.7.3/fabric?ref_type=tags
- https://modrinth.com/mod/cobblemon/version/kF7CvxTo

## Inspección directa de la fuente oficial 1.7.3: almacén de datos por jugador

Se inspeccionaron archivos Kotlin directamente desde la etiqueta oficial `1.7.3` de Cable/Cobblemon. Esto sustituye, para estos hallazgos, la dependencia anterior del espejo de GitHub.

### Confirmado en la etiqueta oficial

- `InstancedPlayerData` representa datos por jugador, contiene un UUID y expone `toClientData()`.
- `PlayerInstancedDataStoreType` define un ID, un decodificador de `RegistryFriendlyByteBuf`, una acción posterior a la decodificación y una acción incremental opcional.
- `PlayerInstancedDataStoreTypes.types` es un mapa mutable. Su función `register(type)` añade tipos nuevos al mapa y `getTypeById(id)` los recupera.
- El comentario de `PlayerInstancedDataStoreManager` describe explícitamente cómo añadir un tipo nuevo: crear el modelo servidor, el modelo cliente y asociar el tipo a un `PlayerInstancedDataFactory`.
- `PlayerInstancedDataStoreManager.setFactory(factory, type)` permite asociar un factory a un tipo. `get`, `saveSingle`, `saveAllStores`, `onPlayerDisconnect` y `syncAllToPlayer` recorren los factories registrados.
- `CachedPlayerDataStoreFactory` carga por UUID, mantiene una caché por UUID, guarda al desconectarse y envía `SetClientPlayerDataPacket` al jugador al que pertenece el registro.
- `Cobblemon.initialize()` crea el manager durante `SERVER_STARTING`, ejecuta `setup(server)`, y después registra explícitamente factories para GENERAL y POKEDEX. En `SERVER_STOPPED` llama `saveAllStores()` y apaga el executor.
- El manager programa guardados periódicos solo para `GENERAL` y `POKEDEX` (intervalo de 120 segundos después de un retraso inicial de 30 segundos). No crea automáticamente una tarea periódica para un tipo personalizado.

### Consecuencia de arquitectura

Hay una ruta de extensión real en el código oficial para registrar un tipo de datos propio y un factory; por tanto, no es correcto afirmar que el registro personalizado esté completamente cerrado o hardcodeado. Sin embargo, el addon debe encargarse de:
1. Registrar su `PlayerInstancedDataStoreType` antes de que se reciban paquetes de ese tipo.
2. Crear y registrar su factory en el manager para cada servidor, respetando el ciclo de vida de `Cobblemon.playerDataManager`.
3. Programar su propio guardado periódico: el manager no lo hace para tipos ajenos a GENERAL/POKEDEX.
4. Implementar el backend con persistencia robusta, guardado al desconectar y guardado final.
5. Verificar el despacho del paquete y la resolución del decodificador en el cliente para confirmar que el mapa mutable de tipos es el registro utilizado en recepción.
6. Evitar condiciones de carrera de inicialización entre el addon y Cobblemon en `SERVER_STARTING`.

### Límites de lo verificado

La fuente oficial confirma las interfaces y métodos anteriores, pero todavía falta verificar directamente el código de recepción de `SetClientPlayerDataPacket`, el orden exacto de inicialización entre mods en Fabric y una compilación contra el artefacto 1.7.3. Tampoco existe todavía código de nuestra implementación. La ruta del almacén personalizado es ahora una candidata técnicamente fundada, no una solución ya probada.

Archivos oficiales inspeccionados:
- `common/.../api/storage/player/InstancedPlayerData.kt`
- `common/.../api/storage/player/PlayerInstancedDataFactory.kt`
- `common/.../api/storage/player/PlayerInstancedDataStoreManager.kt`
- `common/.../api/storage/player/PlayerInstancedDataStoreType.kt`
- `common/.../api/storage/player/PlayerInstancedDataStoreTypes.kt`
- `common/.../api/storage/player/adapter/PlayerDataStoreBackend.kt`
- `common/.../api/storage/player/factory/CachedPlayerDataStoreFactory.kt`
- `common/.../Cobblemon.kt`

Fuentes de código oficial:
- https://gitlab.com/cable-mc/cobblemon/-/raw/1.7.3/common/src/main/kotlin/com/cobblemon/mod/common/api/storage/player/InstancedPlayerData.kt
- https://gitlab.com/cable-mc/cobblemon/-/raw/1.7.3/common/src/main/kotlin/com/cobblemon/mod/common/api/storage/player/PlayerInstancedDataFactory.kt
- https://gitlab.com/cable-mc/cobblemon/-/raw/1.7.3/common/src/main/kotlin/com/cobblemon/mod/common/api/storage/player/PlayerInstancedDataStoreManager.kt
- https://gitlab.com/cable-mc/cobblemon/-/raw/1.7.3/common/src/main/kotlin/com/cobblemon/mod/common/api/storage/player/PlayerInstancedDataStoreType.kt
- https://gitlab.com/cable-mc/cobblemon/-/raw/1.7.3/common/src/main/kotlin/com/cobblemon/mod/common/api/storage/player/PlayerInstancedDataStoreTypes.kt
- https://gitlab.com/cable-mc/cobblemon/-/raw/1.7.3/common/src/main/kotlin/com/cobblemon/mod/common/api/storage/player/adapter/PlayerDataStoreBackend.kt
- https://gitlab.com/cable-mc/cobblemon/-/raw/1.7.3/common/src/main/kotlin/com/cobblemon/mod/common/api/storage/player/factory/CachedPlayerDataStoreFactory.kt
- https://gitlab.com/cable-mc/cobblemon/-/raw/1.7.3/common/src/main/kotlin/com/cobblemon/mod/common/Cobblemon.kt


## Verificación de despacho de paquetes y ciclo de vida Fabric (15 de diciembre de 2026)

### Decodificación del paquete de datos de jugador

Se localizó el archivo `SetClientPlayerDataPacket.kt` en el espejo público de Cobblemon 1.7.3. Su implementación:

1. Escribe/lee el identificador del tipo de datos (`ResourceLocation`).
2. En recepción, resuelve el tipo con `PlayerInstancedDataStoreTypes.getTypeById(typeId)`.
3. Rechaza un identificador desconocido.
4. Invoca el decodificador declarado por ese tipo y conserva el indicador de actualización incremental.

Esto respalda el diseño de un tipo personalizado registrado en ambos lados antes de que se intercambien paquetes. **Límite importante:** la ruta GitLab oficial de este archivo no pudo abrirse en esta inspección. Por tanto, este comportamiento concreto está corroborado en el espejo, pero aún no queda certificado contra el archivo de la etiqueta oficial 1.7.3. No se debe describir como verificación oficial completa hasta cerrar esa comprobación.

### Orden de inicialización y registro

La documentación de Fabric indica que el orden entre los inicializadores de mods no está garantizado. Por ello, no debemos asumir que nuestro `ModInitializer` se ejecutará antes que el de Cobblemon, ni basar la seguridad del registro en ese orden.

Diseño provisional de inicialización:

- **Tipo de datos y decodificador:** registrar el tipo durante la inicialización común del mod, en cliente y servidor, antes de que pueda recibirse un paquete que lo use. El registro debe ser idempotente y fallar de forma explícita ante una colisión de ID incompatible.
- **Factory y backend del servidor:** no intentar acceder al manager antes de que Cobblemon lo haya creado. Evaluar el registro desde el evento Fabric `SERVER_STARTED`, después de que haya terminado `SERVER_STARTING` y Cobblemon haya construido el manager y configurado sus factories incorporados.
- **Sincronización inicial:** comprobar que el registro del factory termina antes del primer evento de sincronización de datos del jugador. Probarlo en servidor dedicado y mundo integrado.
- **Guardados:** el tipo personalizado no recibe automáticamente el guardado periódico reservado a los tipos integrados; el addon conserva la responsabilidad de su propio ciclo de guardado, desconexión y cierre.

El uso de `SERVER_STARTED` es una estrategia de orden provisional basada en el ciclo de vida de Fabric 1.21.1; aún debe probarse contra la implementación concreta de eventos de Cobblemon 1.7.3 y la secuencia real de conexión de jugadores.

### Estado actualizado

- [x] Identificada la ruta oficial de tipos de datos personalizados en Cobblemon 1.7.3.
- [x] Confirmado en la fuente oficial que el manager recorre factories registrados para operaciones de guardado, desconexión y sincronización.
- [x] Confirmado que el manager no programa guardados periódicos automáticos para tipos personalizados.
- [x] Localizado en el espejo 1.7.3 el despacho de `SetClientPlayerDataPacket` a través del registro de tipos.
- [x] Identificada la ausencia de garantía de orden entre inicializadores Fabric.
- [ ] Verificar el archivo `SetClientPlayerDataPacket.kt` contra el código oficial de la etiqueta 1.7.3.
- [ ] Inspeccionar la implementación oficial de `ClientInstancedPlayerData` y los métodos de aplicación completa/incremental del cliente.
- [ ] Verificar el orden real de `SERVER_STARTING`, `SERVER_STARTED` y el primer evento de sincronización de jugador con Cobblemon 1.7.3.
- [ ] Compilar un prototipo mínimo de tipo personalizado en cliente y servidor antes de implementar el almacenamiento definitivo.

No se ha añadido todavía código funcional ni se afirma que la sincronización personalizada esté probada.


### Contrato del modelo cliente y aplicación de datos (espejo 1.7.3; pendiente de cotejo oficial)

La inspección adicional del espejo permite precisar el contrato del lado cliente:

- `ClientInstancedPlayerData` expone `encode(RegistryFriendlyByteBuf)`; es la representación mínima que se serializa hacia el cliente.
- `PlayerInstancedDataStoreType` reúne cuatro piezas: ID, decoder, acción de aplicación completa (`afterDecodeAction`) y acción de aplicación incremental (`incrementalAfterDecodeAction`).
- `SetClientPlayerDataHandler` selecciona la acción completa o incremental según la bandera del paquete.
- `SetClientPlayerDataPacket.decode` resuelve el tipo mediante el registro dinámico antes de invocar su decoder.

Consecuencia: nuestro tipo no solo necesitará un modelo servidor y un codec. También necesitará una representación cliente, un decoder y una acción explícita que aplique el snapshot al estado cliente de investigación. La acción incremental puede mantenerse como no-op inicialmente si enviamos snapshots completos; solo se añadirá un protocolo incremental cuando haya pruebas de consistencia y orden.

La lista de paquetes de Cobblemon registra el paquete genérico `set_client_playerdata`; el ID del tipo viaja dentro del paquete. En el espejo, esto significa que el addon no necesita inventar un nuevo ID de paquete de Cobblemon para cada tipo de datos. Esta conclusión sigue pendiente de verificación contra el árbol oficial 1.7.3.

### Decisión provisional para el primer prototipo

Para reducir riesgo, el primer prototipo debe sincronizar snapshots completos y pequeños del almacén de investigación, sin deltas:

1. El servidor mantiene la autoridad sobre el estado.
2. El paquete contiene únicamente el estado de investigación del jugador destinatario.
3. El cliente reemplaza su snapshot de investigación al recibirlo.
4. Las operaciones de escaneo repetidas no generan cambios ni escrituras si la especie/forma ya está investigada.
5. No se aceptan paquetes cliente que intenten escribir el progreso de investigación de otro jugador.

Los deltas y la optimización de tráfico se posponen hasta que la persistencia, la sincronización inicial y la recuperación tras reconexión estén probadas.


## Base de proyecto Fabric añadida (15 de diciembre de 2026)

Se añadió a la rama `feature/pokedex-scan-foundation` una estructura inicial de desarrollo:

- `settings.gradle` y `gradle.properties`.
- `build.gradle` con Fabric Loom y dependencias de Minecraft 1.21.1, Fabric API y el artefacto Fabric de Cobblemon 1.7.3.
- `fabric.mod.json` con el punto de entrada común.
- Clase Java mínima de inicialización.
- `.gitignore` para salidas locales de Gradle e IDE.

La versión exacta de Cobblemon se fijó con el ID de Modrinth `kF7CvxTo`. La página de publicación declara Fabric, Minecraft 1.21.1 y Java 21.

**Límite actual:** esta estructura todavía no se ha compilado. No se ha añadido la lógica de escaneo, almacenamiento, sincronización ni interfaz. Tampoco se ha elegido una licencia para el proyecto. El siguiente paso es validar el build con JDK 21 y resolver cualquier ajuste de Gradle/dependencias antes de integrar APIs internas de Cobblemon.


## Build pipeline verification

- Added a GitHub Actions workflow that builds the Fabric mod with Java 21.
- The first run exposed a repository-mode conflict introduced by Fabric Loom; the Gradle settings were corrected and the Modrinth Maven repository was restored for the pinned Cobblemon artifact.
- Verified successful run: workflow run `49545363357`, commit `35a99b5e5d699e6af070f601dacd4008c2b881c0`. The `Build mod` step completed successfully.
- This confirms that the current foundation compiles in CI. It does **not** mean the scanner/research feature has been implemented or tested in Minecraft.
- Current code remains an initialization-only Fabric entrypoint. Next milestone remains verifying the exact 1.7.3 client data and Pokédex GUI integration path before adding gameplay behavior.


## Official 1.7.3 Pokédex GUI and client-sync investigation

The official upstream 1.7.3 tag was inspected directly for `PokedexGUI.kt` and `ClientPokedexManager.kt`.

### Verified in official upstream source

- `PokedexGUI.updateTabInfoElement()` computes `canDisplay` using whether the selected form is in `CobblemonClient.clientPokedexData.getCaughtForms(selectedEntry)`.
- `displaytabInfoElement()` uses the same caught-form gate to activate the tabs; the tab-arrow render check also uses caught forms.
- When the gate passes, the GUI reads the species form's existing data directly: `pokedex`, `abilities`, `height`, `weight`, `baseScale`, `baseStats`, `riding`, and `drops`.
- The moves tab branch is commented out in this GUI version, so moves must not be promised as part of the first implementation.
- The official `ClientPokedexManager` is a `ClientInstancedPlayerData` that encodes/decodes species records and assigns the decoded manager to `CobblemonClient.clientPokedexData`. This confirms that the ordinary Pokédex UI is backed by a dedicated client-side mirror of player data.

### Design decision refined

A separate research record remains necessary: changing Cobblemon's caught-form records would falsify capture progress. The GUI integration should change only the *visibility predicate* so a detail form is eligible when either:
1. Cobblemon reports that form as actually caught; or
2. our add-on's player-specific research store reports that exact species/form as scanned.

The caught icon, owned count, caught filters, and all Cobblemon capture records must remain untouched.

### Sync-path caveat

The official source also confirms the built-in `ClientPokedexManager` decoder constructs a packet specifically with the built-in `POKEDEX` type and replaces the built-in client Pokédex manager. Do not try to smuggle research flags into `SpeciesDexRecord` or overwrite Cobblemon's manager as a shortcut.

A custom player-data type can use Cobblemon's extensible store-type registry and packet decoder route, but the GUI still needs a client-side lookup into that custom data. The packet's dynamic type decoder and client action path must be verified against the exact 1.7.3 artifact before implementation; the official GUI/ClientPokedexManager files are verified, while some packet-handler details currently have only corroborating source-mirror inspection.

### Next implementation proof

1. Verify the exact 1.7.3 scan event class/signature and its lifecycle timing from official source/artifact.
2. Verify the exact client packet registration/decode path and add-on registration timing.
3. Build a small proof-of-concept Mixin targeting only the GUI caught-form visibility predicate, backed by a read-only client research lookup.
4. Keep server-authoritative scanning and persistence as a separate milestone; client UI must never be allowed to grant scan progress.
5. Add tests for scanned-not-caught, caught-without-scan, per-form isolation, and two-player isolation.


## Compatibilidad multidioma e independencia del progreso respecto al idioma (15 de diciembre de 2026)

Requisito funcional confirmado: el idioma elegido por cada jugador solo cambia la presentación de los textos; nunca cambia, reinicia ni condiciona su progreso de escaneo o captura.

### Reglas de diseño

- Persistir especies mediante su identificador de recurso estable (por ejemplo, namespace e ID), nunca mediante el nombre visible traducido.
- Persistir la forma mediante su identificador interno exacto, no mediante etiquetas localizadas.
- Mantener el estado de investigación/escaneo separado del estado de captura de Cobblemon. Cambiar de idioma no puede convertir uno en otro.
- Resolver los nombres, descripciones y demás textos mediante los mecanismos de traducción/localización del juego y de Cobblemon al mostrar la interfaz.
- Los textos nuevos del addon deben usar claves de traducción, con recursos separados por locale (inicialmente español e inglés, por ejemplo `es_es.json` y `en_us.json`).
- No usar nombres visibles, frases traducidas ni textos de botones como claves de datos, condiciones de lógica o identificadores persistentes.
- No sobrescribir ni duplicar innecesariamente las traducciones originales de Cobblemon; reutilizar sus datos/localizaciones cuando sea posible.
- Los registros guardados deben ser portables entre idiomas y conservarse al cambiar de español a inglés, volver al español o usar otro idioma compatible.

### Pruebas de aceptación multidioma

1. En español, escanear una especie/forma y capturar otra.
2. Cambiar el cliente a inglés sin borrar ni migrar los datos.
3. Verificar que el primer Pokémon siga como escaneado y no capturado, y el segundo como capturado.
4. Verificar que los textos de la interfaz y los datos descriptivos se presenten en inglés cuando exista traducción.
5. Volver a español y comprobar que ambos estados siguen intactos.
6. Repetir con dos jugadores que usen idiomas distintos en el mismo servidor: cada jugador debe ver la interfaz en su idioma, sin mezclar ni alterar sus progresos.

Este requisito forma parte de la arquitectura y de los criterios de aceptación; todavía no hay implementación multidioma ni pruebas ejecutadas porque la lógica de juego aún no se ha añadido.


## Continuación de verificación de API (15 de diciembre de 2026)

Se intentó cerrar la verificación pendiente de `PokemonScannedEvent`, `FinishScanningHandler` y `SetClientPlayerDataPacket` directamente contra la etiqueta oficial 1.7.3. Las rutas raw de GitLab no fueron accesibles desde la herramienta de consulta en esta sesión y la búsqueda indexada no devolvió esos archivos. Tampoco se encontraron las rutas equivalentes bajo las ubicaciones inicialmente probadas en el espejo de GitHub; no se debe interpretar un 404 de ruta como prueba de que la API no exista.

Se encontró una referencia técnica de red/eventos para Cobblemon 1.8.4 que enumera `POKEMON_SCANNED` con `PokemonScannedEvent` y campos `player`, `scannedPokemonEntityData`, `scannedEntity` y `context`, además de los paquetes de escaneo. **No se usa como prueba de compatibilidad con 1.7.3**: es una versión posterior y solo sirve como pista para localizar las clases al inspeccionar el artefacto correcto.

### Decisión de seguridad

- Mantener como pista, no como API compilable confirmada, la firma del evento obtenida previamente del espejo 1.7.3.
- No escribir todavía el listener ni el Mixin basándose en firmas no verificadas.
- La próxima verificación debe hacerse desde el artefacto Fabric exacto `kF7CvxTo` o desde archivos oficiales de la etiqueta `1.7.3`, inspeccionando nombres de clase, firmas, visibilidad y orden de ejecución.
- La compatibilidad multidioma documentada en la sección anterior permanece como requisito independiente y no depende de esta investigación de eventos.

**Estado:** investigación continuada; no se añadió código de gameplay ni se afirma que el evento o el paquete estén ya compilados/probados contra el binario 1.7.3.


## Localización de las clases de escaneo y sincronización (15 de diciembre de 2026)

Se localizaron las rutas correctas en el espejo comunitario MayIHaveK/cobblemon-1.7.3 (rama master). Esto mejora la investigación previa, pero sigue siendo evidencia de un espejo, no una verificación del artefacto oficial/binario.

### Hallazgos corroborados en el espejo 1.7.3

- PokemonScannedEvent está en common/src/main/kotlin/com/cobblemon/mod/common/api/events/pokedex/scanning/PokemonScannedEvent.kt. Sus propiedades incluyen player: ServerPlayer, scannedPokemonEntityData: PokedexEntityData, scannedEntity: ScannableEntity, además de isOwned y context.
- FinishScanningHandler está en common/src/main/kotlin/com/cobblemon/mod/common/net/serverhandling/pokedex/scanner/FinishScanningHandler.kt.
- El orden visible del handler es importante: obtiene la información del escaneo; si el Pokémon pertenece al jugador llama a dex.catch(...), de lo contrario llama a dex.encounter(...); después publica POKEMON_SCANNED. El addon no debe llamar a catch ni modificar los datos de captura. El encuentro que Cobblemon registra por su cuenta es comportamiento original del escáner, no un registro de captura creado por el addon.
- PokedexEntityData expone getApparentSpecies() y getApparentForm(), resolviendo correctamente los datos aparentes de disfraces. La clave de investigación deberá usar especie y forma aparentes del resultado validado, no el nombre traducido ni una suposición basada solo en la entidad.
- SetClientPlayerDataPacket lee un identificador de tipo de datos y resuelve el decoder mediante PlayerInstancedDataStoreTypes.getTypeById. El handler del cliente ejecuta el callback de decodificación del tipo.
- PlayerInstancedDataStoreTypes.types aparece como mapa mutable y ofrece register; PlayerInstancedDataStoreManager.factories también es mutable y ofrece setFactory. Esto respalda la posibilidad de un tipo de datos personalizado, sujeto a verificar la compatibilidad binaria exacta.
- El paquete genérico SetClientPlayerDataPacket sí aparece en la lista fija de paquetes de Cobblemon; el tipo de datos que transporta se resuelve dinámicamente. El addon no debe registrar una segunda copia del mismo paquete genérico.

### Riesgo de ciclo de vida detectado

En el espejo, Cobblemon crea el manager durante SERVER_STARTING y llama a setup(server) antes de registrar las factories integradas GENERAL y POKEDEX. Por tanto, no basta con registrar la factory en cualquier inicializador común: debemos comprobar el orden real de eventos de Fabric/Cobblemon y asegurar que nuestro tipo y factory se registren en una ventana válida, con backend preparado y guardado periódico propio. No se debe asumir que el manager programa automáticamente el guardado periódico de tipos personalizados.

### Estado de verificación

- Rutas y firmas de las clases anteriores: localizadas en el espejo comunitario.
- Orden del evento respecto a encounter/catch: visible en el handler del espejo.
- Equivalencia exacta del espejo con el tag oficial 1.7.3 y compatibilidad binaria: pendiente.
- Descarga/inspección del JAR Fabric exacto kF7CvxTo: pendiente; la página de Modrinth confirma versión, loader, Minecraft y coordenadas Maven, pero la descarga directa no se completó en esta sesión.
- No se añadió listener, Mixin ni código de gameplay. La implementación espera la verificación del artefacto oficial y del ciclo de vida.


## Firma y orden exactos del evento en el espejo (15 de diciembre de 2026, ampliación)

Se recuperaron los archivos usando las rutas correctas del árbol del espejo comunitario:

- PokemonScannedEvent.kt confirma el constructor con player: ServerPlayer, scannedPokemonEntityData: PokedexEntityData y scannedEntity: ScannableEntity. isOwned se calcula comparando el UUID del dueño del Pokémon con el UUID del jugador.
- FinishScanningHandler.kt confirma el orden concreto: valida entidad/rango/tiempo; resuelve PokedexEntityData; obtiene newInformation; si la entidad es un PokemonEntity cuyo owner es el jugador, llama a dex.catch(scannableEntity.pokemon); en caso contrario llama a dex.encounter(pokedexEntityData); luego publica POKEMON_SCANNED y envía ServerConfirmedRegisterPacket al jugador.
- Por tanto, el addon debe escuchar POKEMON_SCANNED y usar scannedPokemonEntityData.getApparentSpecies()/getApparentForm() como entrada de investigación. No debe llamar a dex.catch ni dex.encounter, ni intentar impedir el comportamiento normal del escáner. Para un Pokémon salvaje no propietario, el handler de Cobblemon registra encounter; eso no equivale a captura.
- SetClientPlayerDataPacket.kt confirma que el paquete transporta el ID del tipo, el indicador incremental y los datos serializados; decode resuelve el tipo en PlayerInstancedDataStoreTypes y usa su decoder.
- SetClientPlayerDataHandler.kt confirma que el cliente ejecuta incrementalAfterDecodeAction o afterDecodeAction según el indicador. La sincronización del estado de investigación puede aprovechar este mecanismo si se verifica la inicialización del tipo antes de recibir paquetes.

Estos archivos pertenecen al espejo comunitario MayIHaveK/cobblemon-1.7.3. Aún no equivalen a una comprobación del JAR oficial kF7CvxTo; no se implementa el listener hasta cerrar esa verificación y el ciclo de vida.


## Estrategia de inicialización del tipo de datos personalizado (15 de diciembre de 2026)

Se define una separación provisional de dos fases para evitar depender del orden de inicialización entre mods:

1. **Registro temprano del tipo y su decoder:** registrar el identificador estable del tipo de investigación y el decoder cliente durante la inicialización normal del addon. El decoder debe existir antes de que pueda recibirse cualquier paquete que lo mencione.
2. **Conexión tardía de la factory:** esperar a `ServerLifecycleEvents.SERVER_STARTED` para obtener el administrador de datos de Cobblemon, preparar nuestra factory/backend y registrarla. Fabric documenta que `SERVER_STARTED` se dispara cuando el servidor ya está iniciado y a punto de ejecutar su primer tick; en cambio, `SERVER_STARTING` ocurre antes de cargar el administrador de jugadores y los mundos.

La secuencia de Cobblemon observada en su fuente de inicialización crea el `PlayerInstancedDataStoreManager`, configura el backend y registra las factories integradas durante su callback de inicio. El callback posterior de Fabric `SERVER_STARTED` evita asumir que nuestro inicializador común se ejecuta después del callback de Cobblemon en `SERVER_STARTING`.

**Condiciones pendientes antes de codificar:**
- Confirmar contra el artefacto oficial 1.7.3 la visibilidad/acceso al administrador de datos y al método de registro de factory.
- Confirmar que no existe una ventana de conexión de jugador anterior a nuestro registro en `SERVER_STARTED` para los tipos de servidor soportados.
- Registrar el tipo de datos en el cliente y servidor antes de cualquier paquete entrante; no depender de que el cliente reciba primero un paquete de registro.
- Si la API interna no ofrece acceso estable al administrador o el registro tardío no es seguro, usar almacenamiento propio con login sync explícito en lugar de forzar una integración frágil.

Esta es una estrategia de ciclo de vida fundamentada en la secuencia de eventos, no una implementación probada. No se ha añadido todavía código de gameplay ni se afirma que la factory personalizada funcione.


## Precisión del cierre seguro del servidor (15 de diciembre de 2026)

Se revisó la semántica de los eventos de ciclo de vida de Fabric 1.21.1 en la documentación de la API cercana a la versión fijada por el proyecto (0.102.1; el proyecto usa 0.104.0):

- `SERVER_STARTED` ocurre cuando el servidor ya está iniciado y está a punto de ejecutar su primer tick; los mundos ya están activos.
- `SERVER_STOPPING` ocurre antes de cerrar el canal de red y antes de desconectar jugadores; los mundos siguen disponibles.
- `SERVER_STOPPED` ocurre después de descargar mundos y jugadores.

### Consecuencia para nuestro guardado

- El guardado final propio debe comenzar en `SERVER_STOPPING` o antes, mientras el estado de los jugadores todavía está disponible. No se debe depender exclusivamente de `SERVER_STOPPED` para leer datos de jugadores.
- Las escrituras pendientes deben drenarse/esperarse de forma acotada y con resultado verificable antes de terminar el servicio de persistencia. Si no se puede confirmar una escritura, se registra el fallo y se conserva el último archivo válido; nunca se reemplaza con un snapshot incompleto.
- El guardado al desconectarse cada jugador y el guardado periódico siguen siendo necesarios; el cierre del servidor es una última barrera, no el único mecanismo.
- Esta semántica de Fabric no demuestra por sí sola el orden de los callbacks internos de Cobblemon ni resuelve la descarga pendiente del artefacto oficial 1.7.3.

**Estado:** semántica de eventos de Fabric corroborada en documentación 1.21.1; el código de persistencia aún no está implementado ni probado.


## Verificación directa de escaneo y almacén de datos en el tag oficial 1.7.3 (15 de diciembre de 2026)

Se pudieron abrir directamente varios archivos raw del tag oficial `1.7.3` en GitLab, por lo que estos puntos ya no dependen únicamente del espejo comunitario.

### Evento y orden de ejecución verificados en upstream

- `PokemonScannedEvent` existe en `api/events/pokedex/scanning` y su constructor recibe `player: ServerPlayer`, `scannedPokemonEntityData: PokedexEntityData` y `scannedEntity: ScannableEntity`. También expone `isOwned` y un contexto Molang con jugador, Pokémon, disfraz, entidad e indicador de propiedad.
- `FinishScanningHandler.handle(...)` valida la entidad, el rango y el tiempo de escaneo; obtiene `PokedexEntityData`; después registra el Pokémon como capturado si pertenece al jugador o como encuentro en caso contrario; finalmente publica `POKEMON_SCANNED` y envía la confirmación al jugador.
- Por tanto, el listener del addon debe ser observador: no debe llamar a `catch`, `obtain` ni `encounter`. El escaneo nativo ya actualizó el registro que Cobblemon considera correcto antes de publicar el evento.
- `PokedexEntityData` expone `getApparentSpecies()` y `getApparentForm()`; ambos eligen la especie/forma del disfraz cuando existe y, de lo contrario, la del Pokémon real. La clave persistente de investigación debe derivarse de estos valores aparentes para reflejar lo que el jugador escaneó.

### Extensión del almacén de datos confirmada en upstream

- `PlayerInstancedDataStoreTypes.types` es un mapa mutable; `register(type)` agrega un tipo y `getTypeById(id)` lo resuelve.
- `PlayerInstancedDataStoreManager` expone `factories` y `setFactory(factory, dataType)`, además de operaciones para obtener datos por UUID, guardar datos, guardar todos los datos de un tipo, sincronizar las factories al jugador y notificar desconexiones.
- `setup(server)` programa guardados periódicos únicamente para los tipos integrados `GENERAL` y `POKEDEX` (30 segundos de demora inicial y 120 segundos de intervalo). Un tipo personalizado no debe asumir que recibe ese guardado periódico automáticamente.
- Esto confirma que Cobblemon 1.7.3 contiene un patrón interno extensible de tipos/factories por jugador. No confirma todavía que sea la mejor API pública/estable para addons ni resuelve el momento seguro de registrar nuestra factory.

### Decisiones actualizadas

1. El evento oficial `POKEMON_SCANNED` es el punto de observación preferido para aceptar una investigación, sujeto a verificar cómo se registra el listener desde Fabric y a compilar contra el artefacto.
2. El registro usa UUID del jugador + identificador estable de especie + nombre interno exacto de forma aparente.
3. El addon nunca altera el estado de captura ni intenta impedir el `encounter` nativo.
4. Si se usa el manager de Cobblemon, la factory personalizada debe implementar su propia política de guardado periódico y cierre; no basta con `setFactory`.
5. La sincronización al cliente debe seguir siendo privada para el jugador propietario. La ruta exacta de decoder/paquete todavía requiere verificación independiente.

**Alcance de esta verificación:** se inspeccionaron directamente los archivos oficiales `PokemonScannedEvent.kt`, `FinishScanningHandler.kt`, `PokedexEntityData.kt`, `ScannableEntity.kt`, `PlayerInstancedDataStoreTypes.kt` y `PlayerInstancedDataStoreManager.kt` del tag 1.7.3. No se descargó ni inspeccionó el JAR binario Modrinth `kF7CvxTo`, no se compiló un listener y no se añadió lógica de gameplay. La verificación de firmas contra el JAR y la integración cliente siguen pendientes.


### Interfaces de datos por jugador verificadas en upstream (ampliación)

También se inspeccionaron los archivos oficiales `InstancedPlayerData.kt`, `PlayerInstancedDataFactory.kt` y `PlayerInstancedDataStoreType.kt` del tag 1.7.3:

- `InstancedPlayerData` exige un UUID de propietario y `toClientData()`, que convierte el modelo del servidor a su representación cliente.
- `PlayerInstancedDataFactory` define explícitamente `setup`, `getForPlayer` por jugador/UUID, `saveAll`, `saveSingle`, `onPlayerDisconnect` y `sendToPlayer`.
- `PlayerInstancedDataStoreType` recibe un decoder que construye `SetClientPlayerDataPacket`, una acción `afterDecodeAction` y una acción incremental opcional.
- Esto confirma que el contrato del modelo/factory/representación cliente está definido en el código oficial. No equivale a confirmar que todos los detalles sean API estable ni que el registro tardío de una factory externa sea seguro; esas cuestiones siguen pendientes.

La arquitectura de un registro separado por UUID tiene ahora un contrato técnico concreto al que apuntar. La persistencia resistente a fallos y la política de guardado propio siguen siendo responsabilidad del addon, no una garantía automática de la factory.


## Verificación del contrato de persistencia y sincronización del almacén (15 de diciembre de 2026)

Se inspeccionaron directamente en el tag oficial 1.7.3 `CachedPlayerDataStoreFactory.kt`, `PlayerDataStoreBackend.kt`, `InstancedPlayerData.kt`, `PlayerInstancedDataStoreTypes.kt`, `PlayerInstancedDataStoreManager.kt` y `Cobblemon.kt`.

### Lo que el código oficial permite

- El registro de tipos (`PlayerInstancedDataStoreTypes.types`) es mutable y `register(type)` inserta el tipo por su `ResourceLocation`. El decoder del tipo es parte del objeto registrado.
- `InstancedPlayerData` define la propiedad `uuid` y `toClientData()`. Es el contrato de datos propiedad de un jugador.
- `PlayerDataStoreBackend` define `load(UUID)`, `save(data)` y `setup(server)`. Esto permite que el addon controle el formato y la política de persistencia.
- `CachedPlayerDataStoreFactory` mantiene un mapa de datos por UUID. `getForPlayer` carga el backend si el jugador no está en caché; `onPlayerDisconnect` guarda y luego expulsa la entrada; `sendToPlayer` convierte los datos a representación cliente y envía `SetClientPlayerDataPacket` al jugador destinatario.
- `PlayerInstancedDataStoreManager.syncAllToPlayer` recorre las factories registradas, así que una factory añadida antes de la sincronización de entrada puede participar en el flujo normal de datos del jugador.
- En `Cobblemon.kt`, el callback `DATA_SYNCHRONIZED` llama a `playerDataManager.syncAllToPlayer(player)`. Durante `SERVER_STARTING` se crea el manager y se configuran las factories integradas. El callback `SERVER_STARTED` ocurre después de esa fase de inicialización y antes del primer tick del servidor; es una ventana candidata para preparar nuestra factory antes de que un jugador pueda completar su sincronización de entrada.
- En el cierre, Cobblemon llama a `saveAllStores()` desde `SERVER_STOPPED` y después apaga su propio `saveExecutor`. La caché de la factory conserva las entradas incluso si los jugadores ya fueron desconectados, salvo que la propia factory las haya expulsado.

### Precauciones importantes descubiertas

- `CachedPlayerDataStoreFactory.saveAll()` itera la caché y llama a `backend.save(data)` directamente; el método no implementa por sí mismo escritura asíncrona ni snapshots inmutables. No debemos asumir que Cobblemon resuelve nuestras garantías de concurrencia.
- `onPlayerDisconnect` guarda antes de quitar la entrada de la caché. Nuestro backend debe capturar un snapshot seguro y confirmar/reintentar la escritura sin perder una versión más reciente.
- La factory debe ejecutar explícitamente `setup(server)` antes de registrarse mediante `setFactory`, porque `setFactory` solo añade la asociación y no configura la factory.
- La tarea periódica del manager continúa limitada a `GENERAL` y `POKEDEX`. El tipo personalizado necesita un guardado periódico propio.
- El guardado final de Cobblemon ocurre en `SERVER_STOPPED`, después de descargar jugadores y mundos. Puede servir como última llamada a `saveAll()` sobre los datos que sigan en caché, pero nuestro propio cierre seguro debe iniciar antes, durante `SERVER_STOPPING`, y drenar las escrituras pendientes con resultado comprobado.
- El paquete `SetClientPlayerDataPacket` y su decoder exacto todavía no se han podido inspeccionar directamente en upstream desde esta sesión. La ruta de sincronización de alto nivel sí está confirmada; la implementación concreta de `ClientInstancedPlayerData` y la recepción del paquete siguen pendientes.

### Diseño provisional más concreto

Usar el contrato de Cobblemon para identidad, caché y entrega privada al jugador, pero mantener el backend y el coordinador de escrituras bajo control del addon:

1. Registrar el tipo cliente/servidor durante la inicialización común, antes de que pueda llegar un paquete.
2. En `SERVER_STARTED`, construir el backend, llamar a `factory.setup(server)` y registrar la factory en `Cobblemon.playerDataManager`.
3. Mantener registros del servidor por UUID y claves estables especie/forma.
4. En cada escaneo aceptado, actualizar el modelo en el hilo del servidor y encolar un snapshot inmutable con revisión monotónica.
5. Enviar al cliente solo el snapshot de su jugador mediante el contrato de datos cliente; la GUI consulta esa copia, pero nunca puede escribir progreso.
6. Ejecutar guardado periódico propio y guardado por desconexión; iniciar flush en `SERVER_STOPPING`. Mantener `backend.save` idempotente para la llamada final de `saveAllStores()` de Cobblemon.
7. No reutilizar sin cambios `CachedPlayerDataStoreFactory` si no podemos garantizar la seguridad de sus snapshots/escrituras; una factory propia puede implementar el mismo contrato con caché y cola ordenada.

**Estado:** contrato oficial de factory/backend y envío por jugador verificado en el tag 1.7.3. La sincronización de alto nivel queda respaldada por `DATA_SYNCHRONIZED` y `syncAllToPlayer`. Aún no se ha compilado la implementación del addon ni se ha inspeccionado el binario JAR exacto. La API del paquete cliente y el punto de integración del Mixin siguen pendientes.


## Contrato concreto del paquete de sincronización (15 de diciembre de 2026)

Se recuperaron las fuentes de estas clases desde el espejo comunitario público `MayIHaveK/cobblemon-1.7.3` (rama predeterminada), después de que las rutas raw del tag oficial no pudieran abrirse en esta sesión:

- `api/storage/player/client/ClientInstancedPlayerData.kt`
- `net/messages/client/SetClientPlayerDataPacket.kt`
- `api/storage/player/PlayerInstancedDataStoreType.kt`
- `api/storage/player/PlayerInstancedDataStoreTypes.kt`

### Contrato observado en el espejo

- `ClientInstancedPlayerData` requiere `encode(RegistryFriendlyByteBuf)`; por tanto, nuestra representación cliente debe implementar su serialización explícitamente.
- `SetClientPlayerDataPacket` contiene `type`, `playerData` e `isIncremental`.
- Al codificar, escribe el ID de tipo, el indicador incremental y después el contenido de `playerData`.
- Al decodificar, lee el ID de tipo, resuelve el tipo con `PlayerInstancedDataStoreTypes.getTypeById`, lee el indicador incremental y llama al decoder registrado para ese tipo.
- `PlayerInstancedDataStoreType` recibe el decoder del paquete, `afterDecodeAction` y una acción incremental opcional.
- `PlayerInstancedDataStoreTypes.register(type)` registra el tipo en un mapa mutable indexado por ResourceLocation.

### Consecuencia para nuestra implementación

La representación cliente no puede ser solo un objeto de datos local: necesita implementar `encode(buf)` y tener un decoder simétrico que reconstruya el paquete para el tipo registrado. El registro del tipo debe existir tanto en el entorno cliente como en el servidor antes de que se procese un paquete con ese ID. El identificador del tipo debe ser estable y propio del addon.

El paquete genérico ya pertenece a Cobblemon; no debemos registrar otro paquete con el mismo propósito ni inventar un canal duplicado. La factory de Cobblemon puede seguir siendo responsable de enviar el objeto cliente al jugador propietario, mientras que nuestro tipo decide cómo decodificarlo y aplicarlo en el cliente.

### Límite de verificación

Estos detalles provienen del espejo comunitario, no de una inspección directa del JAR oficial Fabric `kF7CvxTo`. Las clases oficiales de tipo/registro y el contrato de factory/backend ya se habían inspeccionado en el tag upstream 1.7.3, y concuerdan con estas firmas, pero la equivalencia binaria exacta del paquete y la interfaz cliente sigue pendiente. No se debe tratar este hallazgo como compilación ni como prueba funcional.

**Estado:** contrato de serialización y decoder localizado en el espejo; verificación oficial del binario, compilación y pruebas de ida/vuelta cliente-servidor pendientes. No se añadió código de gameplay.


## Integración de la interfaz: dos comprobaciones independientes (15 de diciembre de 2026)

Se revisó con más detalle el flujo de selección y presentación de la Pokédex 1.7.3 en el código fuente público del espejo comunitario. El resultado identifica dos comprobaciones de visibilidad que deben tratarse juntas:

1. `displaytabInfoElement(...)` activa los botones de pestaña solo cuando la forma seleccionada pertenece a `clientPokedexData.getCaughtForms(entry)`.
2. `updateTabInfoElement()` vuelve a comprobar la misma condición en `canDisplay`; solo entonces carga la descripción, habilidades, tamaño, estadísticas y drops desde los datos de la forma. Si la condición no se cumple, los widgets conservan su presentación de información bloqueada/placeholder.

La selección inicial de forma se basa en `getEncounteredForms(entry).firstOrNull()`. Esto encaja con el escaneo nativo de Pokémon salvajes, que registra un encuentro, y permite seleccionar la forma observada sin convertirla en capturada.

### Diseño de integración UI

La condición conceptual que debe reemplazar a la condición exclusiva de captura es:

`canRevealDetails = isCaught(form) || isResearched(form)`

Debe aplicarse tanto a la activación visual de las pestañas como a la carga del contenido. El segundo término consultará exclusivamente nuestro registro local sincronizado del jugador. El primer término preserva el comportamiento vanilla para Pokémon capturados.

No se debe cambiar:
- `getCaughtForms` ni los datos que devuelve.
- El icono de captura, los contadores, los filtros o el progreso de captura.
- La selección de especies/otras formas para simular que fueron investigadas.
- Los datos base de `Species` o `Form`; solo cambia el permiso de presentación de los widgets.

### Pendiente antes del Mixin

- Confirmar los descriptores JVM exactos y visibilidad de los métodos contra el JAR Fabric 1.7.3.
- Confirmar que el Mixin se carga únicamente en cliente y que el registro de investigación está disponible al abrir la Pokédex.
- Verificar qué valor interno identifica de forma estable la forma seleccionada. `displayForm` es un dato de presentación y no debe convertirse en clave persistente.
- Probar formas alternativas y Pokémon con varias formas para evitar que la primera forma encontrada desbloquee las demás.

**Estado:** se identificaron las dos condiciones UI que deben admitir la investigación, pero la inspección de este detalle proviene del espejo comunitario. No se ha añadido todavía un Mixin ni se afirma que la interfaz esté modificada.


## Refinamiento de identidad de forma y puntos de UI (15 de diciembre de 2026)

Se inspeccionaron las definiciones de `PokedexEntry`, `PokedexForm` y `ClientPokedexManager` en el espejo comunitario de Cobblemon 1.7.3.

Hallazgos:
- `PokedexEntry.speciesId` es un `ResourceLocation`, por lo que la especie tiene una identidad técnica estable independiente del idioma.
- `PokedexForm.displayForm` es un `String` de configuración/presentación (valor por defecto `"Normal"`); no debe asumirse automáticamente que sea el ID persistente de una forma Pokémon.
- La GUI usa `displayForm` para buscar `species.forms.find { it.name.equals(formName, ignoreCase = true) }`. La clave persistente del addon debe derivarse de la identidad interna de la forma de especie resuelta, no del texto traducido ni del nombre mostrado al usuario.
- `ClientPokedexManager` implementa `ClientInstancedPlayerData`, serializa su mapa de registros y ofrece acciones completas e incrementales. Nuestro tipo independiente puede seguir el mismo patrón sin reutilizar ni modificar el mapa vanilla.
- `canSelectTab` exige que la forma seleccionada esté en `getEncounteredForms(entry)`; el escaneo nativo ya registra un encuentro para Pokémon salvajes. No hay motivo para relajar ese requisito como parte del primer cambio: el desbloqueo de detalles y la selección de pestañas son reglas distintas.

### Consecuencia

El registro de investigación se consultará con una clave compuesta por `PokedexEntry.speciesId` y el identificador interno resuelto de la forma Cobblemon. La etiqueta `displayForm` servirá únicamente como puente de selección en la GUI. Antes de escribir el Mixin hay que comprobar cómo obtener de forma inequívoca la forma interna seleccionada para cada entrada, especialmente en formas cosméticas o variantes.

### Estado de verificación

- Confirmadas en fuente de espejo las declaraciones Kotlin y el flujo de selección.
- No se ha inspeccionado el bytecode oficial del JAR Fabric 1.7.3; por tanto, los descriptores JVM, campos estáticos/getters Kotlin y puntos de inyección todavía no están certificados.
- No se añadió código de interfaz ni persistencia funcional.


## Verificación del bytecode del JAR Fabric oficial 1.7.3 (15 de diciembre de 2026)

Se resolvió mediante Gradle el artefacto Fabric de Cobblemon 1.7.3 usado por el proyecto y se inspeccionó su bytecode con `javap -p -c`. La ejecución de GitHub Actions compiló correctamente y publicó el artefacto `cobblemon-1.7.3-bytecode-diagnostics`.

- Run: https://github.com/joseapo/Cobblemon-Full-Pokedex-Scan/actions/runs/49576391412
- Commit de diagnóstico: `28cddc845a79e5673d5081c2c3899d58dade409a`
- JAR resuelto por Loom: `build/loom-cache/remapped_working/net_fabricmc_yarn_1_21_1_1_21_1_build_3_v2.maven.modrinth-MdwFAVRL-kF7CvxTo.jar`
- SHA-256 del JAR remapeado: `db528f024083236be52262bd1ac7958adcfda5d2580b44da5fd2063a0cd7d36b`

### Comprobaciones UI verificadas contra el bytecode

- `PokedexGUI.displaytabInfoElement(int, boolean)` obtiene `ClientPokedexManager.getCaughtForms(selectedEntry)`, comprueba si contiene `selectedForm` y usa ese resultado para activar/desactivar los botones de pestaña.
- `PokedexGUI.updateTabInfoElement()` repite la comprobación de forma capturada antes de cargar los datos. Cuando pasa, resuelve la especie desde `selectedEntry.speciesId`, busca el `FormData` cuyo `name` coincide sin distinguir mayúsculas con `PokedexForm.displayForm` y, si no encuentra coincidencia, usa `Species.standardForm`.
- El método carga directamente datos de `FormData`: descripción (`pokedex`), habilidades, altura/peso/escala, estadísticas, conducción y drops.
- `PokedexGUI.canSelectTab(int)` es una comprobación separada basada en `getEncounteredForms(entry)`. No es la condición de captura usada para revelar los detalles.

Esto confirma en el binario objetivo que el cambio visual necesita atender al menos los dos puntos anteriores: activación de pestañas y carga de contenido. No hace falta ni se debe alterar `getCaughtForms`, el registro de captura, los contadores ni los filtros.

### Identidad técnica de especie y forma: hallazgo y límite

- `Species.getResourceIdentifier()` devuelve un identificador Minecraft (`Identifier`) que incluye namespace y path; es preferible a nombres traducidos para identificar la especie.
- `FormData.formOnlyShowdownId()` deriva un texto de `FormData.name`: lo convierte a minúsculas con `Locale.ROOT` y elimina caracteres mediante la expresión regular de Showdown.
- `FormData.showdownId()` concatena el identificador Showdown de la especie con el identificador normalizado de la forma.
- El nombre de forma no es una etiqueta traducida de UI, pero el identificador Showdown es derivado y normalizado; no se debe asumir que sea una clave persistente sin colisiones o estable ante cambios de datos. Tampoco debe usarse `PokedexForm.displayForm` como clave.

Por tanto, queda verificado el acceso a la especie y a la forma resuelta desde la selección de la Pokédex, pero la clave persistente final de forma sigue pendiente. El siguiente análisis debe comparar `FormData.aspects`, nombre interno, especie y variaciones para determinar una identidad exacta que distinga formas y variantes cosméticas sin depender del idioma ni de una etiqueta visual.

### Estado actualizado

La inspección de GUI, firmas y flujo de resolución de forma ya se realizó contra el JAR remapeado real de Cobblemon 1.7.3, no solo contra el espejo comunitario. La compilación del addon sigue siendo de fundación y no contiene todavía lógica de gameplay, Mixin ni persistencia de investigación. El artefacto diagnóstico queda como evidencia reproducible.


## Identidad de formas: análisis del bytecode de FormData (15 de diciembre de 2026)

Se examinó el bytecode de `FormData` y `Species` del JAR remapeado por Loom de Cobblemon 1.7.3.

### Hallazgos

- `FormData.name` es un campo interno serializado en la red; `aspects` también se serializa como una lista independiente.
- `FormData.equals()` y `hashCode()` dependen exclusivamente de `showdownId()`, no de todos los campos ni de la lista de aspectos.
- `formOnlyShowdownId()` toma `name`, aplica minúsculas con `Locale.ROOT` y elimina caracteres con la regex de Showdown.
- `showdownId()` concatena el `showdownId()` de la especie con el identificador normalizado de la forma.
- `Species.showdownId()` usa el ID normalizado para especies del namespace `cobblemon`; para otros namespaces antepone el namespace. El identificador técnico completo de especie se obtiene por separado con `getResourceIdentifier()`.

### Consecuencia para la clave de investigación

El identificador Showdown es una identidad de compatibilidad útil dentro del ecosistema de batalla, y Cobblemon lo utiliza incluso para igualdad de `FormData`. Sin embargo, no es una identidad perfecta garantizada para persistencia: dos nombres internos distintos pueden normalizarse al mismo texto si difieren solo en caracteres eliminados por la regex. La lista `aspects` tampoco debe añadirse sin más a la clave: puede describir aspectos de apariencia o condición, y convertir cada combinación de aspecto en una entrada de investigación podría fragmentar el progreso de una misma forma.

La decisión provisional más segura para la primera versión es persistir el ID completo de especie (`namespace:path`) junto con el nombre interno exacto de `FormData`, conservando mayúsculas/minúsculas y sin normalizarlo. La resolución de la forma seleccionada en la GUI debe hacerse contra el objeto `FormData` real de la especie, no reconstruyendo una forma desde el texto mostrado. Antes de fijar el formato de guardado hay que comprobar si los datapacks/mods pueden definir nombres duplicados o renombrar formas entre versiones; si ocurre, el esquema necesitará una versión y una estrategia de migración explícita.

### Límite y siguiente paso

Este análisis confirma el comportamiento del bytecode de la versión objetivo, pero no demuestra que los nombres de forma sean inmutables entre versiones o datapacks. No se ha implementado todavía el almacén ni el Mixin. El siguiente paso es inspeccionar cómo la GUI mantiene y resuelve `selectedForm`, y definir una función única de clave que reciba la especie y el `FormData` ya resuelto, con pruebas para formas normales, regionales, cosméticas y nombres que colisionen tras normalización.


## Resolución de la forma seleccionada por la GUI (15 de diciembre de 2026)

El bytecode de `PokedexGUI` confirma este flujo:

1. `setSelectedEntry(entry)` guarda la entrada y selecciona la primera forma devuelta por `ClientPokedexManager.getEncounteredForms(entry)`.
2. `updateSelectedForm(newForm)` guarda directamente el objeto `PokedexForm` recibido por la interfaz.
3. Al cargar detalles, la GUI obtiene `selectedForm.getDisplayForm()` y busca en `Species.getForms()` un `FormData` cuyo `getName()` coincida ignorando mayúsculas/minúsculas; si no encuentra coincidencia, usa `Species.getStandardForm()`.
4. La comprobación de captura para mostrar detalles sigue siendo independiente de la selección de forma.

### Implicaciones

- El objeto `PokedexForm` es el estado de selección de la GUI, pero `displayForm` es una cadena de presentación que se utiliza para resolver un `FormData`.
- Nuestra investigación debe asociarse a la forma real de la especie resuelta en el servidor, no a un nombre traducido ni al orden de la lista de formas encontradas.
- La integración de interfaz deberá evaluar tanto la condición de captura como la de escaneo en todos los puntos de control que impiden mostrar detalles. No se modificará `caughtForms`, `encounteredForms`, ni los métodos nativos de captura/encuentro.
- Si la resolución de Cobblemon no encuentra una forma por el texto `displayForm`, el juego recurre a la forma estándar; por tanto, la lógica de investigación no debe asumir que el texto visible demuestra por sí solo la identidad exacta de la forma.

### Verificación pendiente

Se amplió el flujo de diagnóstico de la rama `diagnostic/cobblemon-1.7.3-bytecode` para incluir el bytecode de `PokedexForm` y `PokedexEntry` (commit `2995824d893eea96b29f65d8245039688a6d285b`). Falta recuperar y revisar ese nuevo artefacto antes de cerrar la estrategia de identidad y el punto exacto del Mixin. No se ha implementado todavía lógica de juego.


## Detalle del ciclo de selección de la GUI (bytecode ya disponible)

Se revisaron directamente los métodos `setSelectedEntry`, `updateSelectedForm` y `canSelectTab` del bytecode de `PokedexGUI` en el artefacto de diagnóstico previamente descargado.

- `setSelectedEntry(entry)` guarda la entrada y asigna como selección la primera forma de `ClientPokedexManager.getEncounteredForms(entry)` mediante `firstOrNull()`. No selecciona una forma arbitraria de `Species.getForms()`.
- `updateSelectedForm(form)` almacena el objeto `PokedexForm` recibido y vuelve a actualizar el estado de las pestañas.
- `canSelectTab(index)` requiere que exista una forma seleccionada y que esa misma forma esté incluida en `getEncounteredForms(entry)`; además impide seleccionar el índice de pestaña que ya está activo.
- `updateTabInfoElement()` obtiene la especie desde `selectedEntry.speciesId`, obtiene el texto `selectedForm.displayForm`, comprueba por separado si la forma seleccionada está en `getCaughtForms(entry)` y solo entonces resuelve el `FormData` por nombre (ignorando mayúsculas/minúsculas), con fallback a `standardForm`.

### Consecuencia de integración

El Mixin no debe sustituir el objeto seleccionado ni fabricar entradas nativas. La investigación debe ampliar únicamente la condición que permite mostrar detalles; la selección y navegación nativas siguen dependiendo de las formas encontradas por Cobblemon. Esto es compatible con el requisito del proyecto: un escaneo puede mostrar información sin convertir el registro en captura, y la forma debe haber sido encontrada/escaneada para poder seleccionarla en la GUI nativa.

La igualdad exacta de `PokedexForm` y su codificación aún deben verificarse con el artefacto ampliado antes de asumir cómo Cobblemon distingue internamente dos formularios. El workflow fue ampliado en la rama diagnóstica, pero su nuevo artefacto todavía no se ha inspeccionado en esta sesión.


## Bytecode de PokedexForm y PokedexEntry (15 de diciembre de 2026)

Se recuperó y examinó el artefacto de diagnóstico de la ejecución exitosa de GitHub Actions:

- Run: https://github.com/joseapo/Cobblemon-Full-Pokedex-Scan/actions/runs/49577616387
- Commit diagnóstico: `2995824d893eea96b29f65d8245039688a6d285b`
- Artefacto: `cobblemon-1.7.3-bytecode-diagnostics` (ID `16898878567`)
- El workflow completó correctamente compilación y el paso `Locate and inspect Cobblemon bytecode`.

### PokedexForm: estructura real

El bytecode oficial remapeado de Cobblemon 1.7.3 muestra que `PokedexForm` contiene únicamente:

- `displayForm: String`, inicializado por defecto a `"Normal"`.
- `unlockForms: Set<String>`.
- Getters y setters para ambos campos.
- `clone()`, que copia el texto y crea una copia de los elementos de `unlockForms`.

No aparecen métodos `equals()` ni `hashCode()` declarados en esta clase; tampoco contiene un ID de especie o un ID propio de forma. Por tanto, no debe usarse como clave persistente ni asumirse que su igualdad representa identidad semántica de una forma. Es un objeto de selección/progresión de la Pokédex.

### PokedexEntry: identidad y agrupación

El bytecode confirma estos campos:

- `id: Identifier`
- `speciesId: Identifier`
- `displayAspects: Set<String>`
- `conditionAspects: Set<String>`
- `forms: List<PokedexForm>`
- `variations: List<PokedexCosmeticVariation>`

Esto confirma que `id` y `speciesId` son campos distintos. La entrada de Pokédex puede representar una combinación de aspectos/condiciones de presentación, mientras que `speciesId` identifica la especie subyacente. No debemos confundir el ID de una entrada de Pokédex con el ID canónico de la especie.

El método `combinedWith(other)` clona la entrada y combina las formas comparando sus valores `displayForm` con igualdad exacta de cadena; cuando ya existe el mismo texto, combina sus conjuntos `unlockForms`. El método `add(...)` sigue una estrategia equivalente para las formas añadidas. Esto demuestra que Cobblemon agrupa esos objetos de interfaz por la etiqueta interna `displayForm`, no por un ID técnico independiente de forma.

### Decisión de diseño y límites

1. La investigación persistente seguirá identificando la especie mediante el ID completo `namespace:path`.
2. La forma de investigación se resolverá a partir del objeto `FormData` real de la especie en el servidor. `PokedexForm.displayForm` solo sirve como puente para la selección/renderizado de la Pokédex y no será la clave almacenada.
3. `PokedexEntry.id`, `displayAspects`, `conditionAspects` y `variations` no se añadirán automáticamente a la clave de investigación. Hacerlo podría dividir la investigación de una misma especie/forma por combinaciones de presentación o cosméticas; se requiere una decisión explícita si una variante cosmética debe tener investigación independiente.
4. La igualdad de `PokedexForm` no debe usarse para determinar si dos formas internas son la misma. La GUI resuelve el `FormData` usando el nombre mostrado en `displayForm`, con comparación sin distinguir mayúsculas y fallback a `standardForm`. Nuestra lógica debe detectar y rechazar resoluciones ambiguas en vez de registrar silenciosamente la forma equivocada.
5. El nombre exacto de `FormData` sigue siendo una clave candidata, no una garantía de inmutabilidad entre datapacks o versiones. El formato de persistencia debe llevar versión de esquema y contemplar migración/diagnóstico de claves que dejen de resolver.

### Próximo paso

Antes de escribir el Mixin, comprobar el flujo de codificación/decodificación de `PokedexEntry` y `PokedexForm` y la resolución de las formas aparentes del evento de escaneo contra el mismo JAR. Después definir una función de resolución única que transforme el evento del servidor y la selección de UI en la misma clave canónica, con pruebas de colisión/ambigüedad y variantes cosméticas.

**Estado:** bytecode de ambas clases inspeccionado directamente en el artefacto de diagnóstico de la versión objetivo. No hay todavía implementación de gameplay, Mixin ni persistencia de investigación.


## Tratamiento de Pokémon shiny escaneados (15 de diciembre de 2026)

### Modelo nativo observado

La investigación del modelo de registros de Cobblemon 1.7.3 indica que `FormDexRecord` separa el nivel de conocimiento (`NONE`, `ENCOUNTERED`, `CAUGHT`) de los estados shiny observados y los géneros observados. El flujo nativo del escáner para Pokémon salvajes llama a `PokedexManager.encounter(PokedexEntityData)`; el flujo de captura/obtención usa `obtain(Pokemon)`.

Por tanto, el dato de shiny observado pertenece al registro nativo de la Pokédex del jugador y no debe representarse convirtiendo el conocimiento a `CAUGHT`. El addon no debe duplicar ese dato en su almacén de investigación si Cobblemon ya lo conserva correctamente.

### Requisitos de comportamiento

- Escanear un Pokémon shiny debe conservar la observación shiny en el registro del jugador, si el flujo nativo de Cobblemon la registra.
- El escaneo no debe elevar el conocimiento a `CAUGHT`, modificar contadores de captura ni simular una captura.
- La investigación completa del addon y la observación shiny nativa son datos relacionados pero distintos: la primera permite mostrar detalles; la segunda registra una variación observada.
- Los datos deben permanecer aislados por jugador.
- El caso debe probarse tanto con shiny salvaje como con Pokémon normal, y después de desconexión/reinicio.

### Límite de verificación

La separación de campos de `FormDexRecord` y el comportamiento de `encountered` se identificaron en el análisis de fuente de Cobblemon 1.7.3; esa clase y su ruta exacta de mutación shiny todavía no están incluidas en el artefacto de bytecode inspeccionado directamente en esta sesión. Por ello, aún no se afirma que el shiny de un escaneo se haya probado funcionalmente contra el binario objetivo.

**Próximo paso:** ampliar el diagnóstico del JAR oficial para inspeccionar `FormDexRecord`, `PokedexManager.encounter(PokedexEntityData)` y la extracción de variaciones shiny desde `PokedexEntityData`; después añadir una prueba de integración para shiny escaneado sin captura.


## Verificación de shiny observado durante escaneo (15 de diciembre de 2026)

Se inspeccionó el bytecode del JAR Fabric remapeado por Loom de Cobblemon 1.7.3, descargado mediante el workflow diagnóstico exitoso:

- Run: https://github.com/joseapo/Cobblemon-Full-Pokedex-Scan/actions/runs/49581137682
- Commit diagnóstico: `6dca547e09b2742a69edeb6a3f4460c6a1fc4c78`
- Artefacto: `cobblemon-1.7.3-bytecode-diagnostics` (ID `16900875801`)
- SHA-256 del JAR remapeado en esta ejecución: `959a4e7f98de33a4bd962b12246acf3d8b4245d47a49bd37d015dc7067597823`

### Flujo confirmado en el bytecode

- `FinishScanningHandler.handle(...)` obtiene el `PokedexEntityData` del objetivo escaneado.
- Para un Pokémon salvaje/no perteneciente al jugador, llama a `PokedexManager.encounter(PokedexEntityData)`; la ruta de un Pokémon que pertenece al jugador llama a `catch(Pokemon)`.
- `PokedexManager.encounter(PokedexEntityData)` obtiene la especie aparente y el nombre interno de la forma aparente, obtiene/crea el registro correspondiente y llama a `FormDexRecord.encountered(PokedexEntityData)`.
- `FormDexRecord.encountered(...)` utiliza el progreso `ENCOUNTERED`, no `CAUGHT`.
- Durante `addInformation(...)`, Cobblemon lee `PokedexEntityData.getPokemon().getShiny()` y añade al conjunto `seenShinyStates` el valor `shiny` o `normal`.
- `FormDexRecord.encode/decode` serializa y restaura tanto `seenShinyStates` como el progreso de conocimiento. El registro del jugador también forma parte del sistema nativo de datos de Pokédex.

### Conclusión técnica

El bytecode confirma que el escaneo salvaje de un shiny registra el estado shiny observado en el `FormDexRecord` nativo mientras el progreso se mantiene en `ENCOUNTERED`; no necesita ni debe convertirse en `CAUGHT`. La observación shiny no necesita duplicarse en el almacén de investigación del addon.

Esto es una verificación del comportamiento del código de Cobblemon 1.7.3, no una prueba de juego en ejecución. La aceptación final todavía debe incluir una prueba dentro de Minecraft: escanear un shiny salvaje, confirmar que la Pokédex lo recuerda como shiny visto, confirmar que no aparece como capturado y comprobar que persiste tras salir y volver a entrar.

Esta sección actualiza y reemplaza la limitación de verificación escrita en la sección anterior sobre shiny escaneados.

## Información de fortalezas y debilidades por tipo

Se añade como requisito de diseño de la Pokédex ampliada una sección que explique las relaciones de tipos del Pokémon investigado.

- Mostrar por separado la eficacia ofensiva de sus tipos (contra qué tipos sus movimientos de ese tipo son supereficaces) y sus debilidades/resistencias defensivas (qué tipos de ataques le hacen más o menos daño).
- Calcular los resultados usando la tabla de efectividad de tipos de Cobblemon/la versión objetivo, no mediante listas escritas manualmente para cada especie.
- Para Pokémon de tipo dual, calcular el multiplicador combinado de ambos tipos. Mostrar inmunidades y resistencias múltiples correctamente, evitando simplificar todo a “fuerte” o “débil”.
- Ejemplo de presentación para Charmander (tipo Fuego): ofensivamente, Fuego es supereficaz contra Planta, Hielo, Bicho y Acero; defensivamente, Fuego recibe daño supereficaz de Agua, Tierra y Roca, y resiste Fuego, Planta, Hielo, Bicho, Acero y Hada.
- La sección debe usar claves de traducción para español e inglés. Cambiar el idioma no debe cambiar ni reiniciar el progreso de investigación.
- Esta información debe estar disponible al escanear/investigar, sin exigir captura. No debe alterar registros, estadísticas ni filtros de capturas.

### Verificación pendiente

Antes de implementarlo, localizar en el artefacto Cobblemon 1.7.3 la API o los datos oficiales de tipos y efectividad para reutilizar sus reglas. Añadir pruebas para tipo simple, tipo dual, resistencia doble, debilidad doble e inmunidad. No asumir que “fuerte contra” describe automáticamente la defensa del Pokémon: la interfaz debe separar claramente ataque y defensa.

**Estado:** requisito de producto aceptado; todavía no implementado ni verificado contra la API de tipos del binario.


### Presentación de efectividad: multiplicadores visibles (aclaración de diseño)

El propósito principal de esta sección es evitar que el jugador tenga que consultar una wiki o un navegador externo durante el juego. La Pokédex debe ofrecer la respuesta directamente en Minecraft, de forma rápida y legible.

- Mostrar multiplicadores de daño recibido, no porcentajes de probabilidad: `0×` (inmunidad), `¼×`, `½×`, `1×` (daño normal), `2×` y `4×`.
- Para tipos duales, combinar las efectividades de ambos tipos multiplicando sus factores. Ejemplo: Charizard (Fuego/Volador) recibe `4×` de Roca; `2×` de Agua y Eléctrico; `¼×` de Planta y Bicho; `½×` de Fuego, Lucha, Acero y Hada; y `0×` de Tierra. Los demás tipos quedan en `1×` según la tabla estándar.
- Agrupar los tipos por multiplicador para que la consulta sea inmediata y destacar debilidades cuádruples e inmunidades.
- Mantener separadas las relaciones ofensivas (efectividad de los ataques de los tipos del Pokémon) y defensivas (daño que recibe el Pokémon).
- La lista debe calcularse dinámicamente desde las reglas de tipos de Cobblemon, para que no haya tablas manuales distintas por especie ni errores al añadir nuevos Pokémon o tipos.
- La tabla anterior de Charizard es un ejemplo de presentación basado en la tabla estándar; antes de implementarlo se verificará cualquier particularidad de la versión de combate usada por Cobblemon 1.7.3.

**Criterio de aceptación:** al abrir los detalles de un Pokémon investigado, el jugador puede consultar sus multiplicadores defensivos y sus ventajas ofensivas sin salir de Minecraft. El cambio de idioma solo traduce los nombres y etiquetas; nunca altera los cálculos ni el progreso guardado.


## Independencia entre investigación y captura: ambos caminos revelan información (15 de diciembre de 2026)

La investigación mediante escaneo y la captura son estados distintos, pero **ambos deben permitir consultar la información completa del Pokémon**. Capturar sin escanear no debe dejar al jugador con una ficha incompleta: haberlo capturado también revela sus datos. La diferencia entre ambos caminos es el indicador de captura, no el nivel de información disponible.

### Comportamiento requerido

- **Escanear y no capturar:** se desbloquea la información completa definida para la Pokédex ampliada; el Pokémon no aparece como capturado.
- **Capturar sin escanear:** la captura desbloquea esa misma información completa y Cobblemon muestra el indicador nativo de capturado.
- **Escanear y después capturar:** la información permanece disponible y se añade el estado de capturado.
- **Capturar y después escanear:** la información ya disponible no se pierde ni se duplica; el estado de captura permanece activo.
- **Capturar o escanear una forma:** no debe desbloquear automáticamente los datos de otra forma de la misma especie.

### Regla de datos e interfaz

La disponibilidad de los detalles debe depender de la unión de dos condiciones: **forma investigada por escaneo OR forma capturada**. El indicador/icono de captura, los contadores, filtros y consultas de capturados deben depender exclusivamente del registro real de captura de Cobblemon.

No se debe convertir un escaneo en captura ni simular una captura para desbloquear detalles. Tampoco se debe exigir escaneo adicional a quien ya capturó legítimamente el Pokémon. Ambos caminos habilitan la misma información, pero solo la captura activa el estado de capturado.

### Pruebas de aceptación obligatorias

1. Escanear una especie/forma sin capturarla: aparecen los detalles completos y no aparece como capturada.
2. Capturar una especie/forma sin escanearla: aparecen esos mismos detalles completos y sí aparece como capturada.
3. Escanear y luego capturar: la información permanece y el indicador de captura se activa.
4. Capturar y luego escanear: no se pierde información, no se duplica el progreso y el indicador de captura permanece activo.
5. Repetir ambos caminos con formas regionales distintas y comprobar que el progreso no se mezcla.
6. Confirmar que capturar una forma no revela automáticamente los detalles de otra forma no capturada ni escaneada.

**Principio:** escanear o capturar permite conocer al Pokémon; únicamente capturarlo permite marcarlo como capturado.


### Aclaración: captura previa y escaneo redundante

La captura no solo activa el indicador de capturado: también debe habilitar inmediatamente la misma ficha completa que habilita el escaneo. Por eso, si el jugador captura primero una especie/forma, la Pokédex ya tiene satisfecho el requisito de información y el escáner no debe permitir repetir un escaneo de esa misma especie/forma para obtener lo mismo.

- Si la forma ya está capturada, el intento de escanearla debe rechazarse/no iniciar el proceso; no debe generar otro registro, evento de investigación ni progreso duplicado.
- Si se escanea primero, la investigación habilita los detalles sin marcar captura; una captura posterior solo añade el estado nativo de capturado.
- Si se captura primero, la captura habilita los detalles y el estado nativo de capturado; no hace falta escanear después.
- La comprobación debe hacerse por jugador y por especie/forma exacta. Tener capturada una forma no debe bloquear el escaneo de otra forma que todavía no esté capturada ni investigada.
- Esta regla evita duplicar trabajo y conserva el comportamiento natural: el escaneo sirve para conocer antes de decidir si capturar; cuando ya se capturó, esa decisión ya se tomó y la información está disponible.

**Pruebas adicionales:** capturar una forma y tratar de escanearla después debe dejar intactos los datos y no iniciar el escaneo; capturar una forma no debe impedir escanear otra forma distinta de la misma especie.


## Filosofía de accesibilidad y descubrimiento (15 de diciembre de 2026)

La Pokédex ampliada está pensada para la comunidad, tanto para quienes conocen Pokémon desde hace años como para quienes apenas comienzan. No debe exigir conocimientos previos ni decidir por el jugador qué Pokémon merece la pena usar.

- Presentar tipos, características, fortalezas, debilidades y multiplicadores con nombres claros, iconos distinguibles y explicaciones breves. El color nunca será la única forma de identificar un tipo o estado.
- Explicar la información para que alguien nuevo pueda comprenderla sin consultar una wiki externa, pero permitir que jugadores experimentados la lean rápidamente.
- Informar sin imponer: no etiquetar Pokémon como inútiles ni recomendar abandonar un favorito por no ser la opción competitiva más fuerte. La Pokédex aporta datos; la decisión de formar equipo pertenece al jugador.
- Mantener el descubrimiento como parte esencial de la aventura. Una especie/forma desconocida no debe revelar su ficha completa antes de que el jugador la encuentre y la registre mediante escaneo o captura.
- El escaneo permite conocer antes de decidir si capturar o dejar ir al Pokémon. No entrega Pokémon ni sustituye la exploración.
- La captura también registra automáticamente la información completa de esa especie/forma; si ya está capturada, no se necesita ni se debe repetir el escaneo para conseguir la misma información.
- El progreso y la información deben conservarse al cambiar el idioma. Las claves internas serán identificadores estables, mientras que nombres, etiquetas y explicaciones se traducirán según el idioma elegido.

**Principio de diseño:** “Informar para que el jugador decida, no decidir por él; descubrir y escanear sigue siendo parte de la aventura.”

**Criterio de aceptación:** una persona que no conozca los tipos de Pokémon puede entender por qué una especie recibe cierto multiplicador de daño y usar esa información para decidir si desea capturarla, sin que la interfaz le dicte qué elegir. Una persona experta puede consultar la misma información sin pasos innecesarios.


## Persistencia por jugador e integración con Cobblemon 1.7.3

La inspección del código oficial de Cobblemon 1.7.3 confirma que el sistema de datos instanciados ya ofrece una arquitectura por UUID de jugador. El complemento debe integrarse en ese sistema sin modificar los registros nativos de captura.

### Hechos verificados de la API

- InstancedPlayerData representa datos asociados a un jugador y expone su UUID y una representación para el cliente.
- PlayerInstancedDataStoreManager mantiene los tipos/fábricas de almacenamiento y permite registrar una fábrica mediante setFactory.
- CachedPlayerDataStoreFactory carga por UUID, mantiene una caché, guarda al desconectar y envía los datos únicamente al jugador correspondiente.
- setFactory solo asocia la fábrica; no ejecuta por sí mismo factory.setup(server). La inicialización de la fábrica debe realizarse explícitamente.
- Cobblemon sincroniza sus datos instanciados al jugador cuando termina la sincronización de datos y guarda los stores al detener el servidor.
- El guardado periódico automático de Cobblemon está programado para sus stores integrados. Un store añadido por el complemento no debe asumir que recibirá esa programación.
- El backend de la fábrica en caché invoca save(data) directamente. No se debe asumir que Cobblemon serializa u ordena automáticamente las escrituras del backend.

### Diseño requerido para el complemento

1. Mantener el progreso de investigación en datos propios por UUID; nunca usar el registro nativo de capturas como almacenamiento de escaneos.
2. Preparar y registrar el tipo de datos del complemento durante la inicialización común, y configurar explícitamente su fábrica con el servidor antes de asociarla al administrador.
3. Sincronizar únicamente el registro del jugador propietario. El cliente no será autoridad para conceder investigación ni captura.
4. Implementar guardado periódico propio, guardado al desconectar y vaciado final al detener el servidor. El guardado final debe ser seguro aunque Cobblemon también invoque el backend durante su cierre.
5. Ordenar las escrituras por jugador o usar snapshots/versiones monotónicas para impedir que una escritura antigua termine después de una nueva y sobrescriba progreso reciente.
6. Usar escritura temporal y reemplazo atómico cuando el sistema de archivos lo permita. Si falla una escritura, conservar el estado como pendiente de guardar y reintentar; nunca limpiar el estado sucio por una operación fallida.
7. Diseñar desde el principio un formato versionado con validación y recuperación ante datos dañados. La estrategia concreta de migración y respaldo se definirá antes de activar persistencia de producción.

### Criterios de aceptación

- Dos jugadores nunca comparten ni reciben el progreso de investigación del otro.
- Reiniciar o desconectar no pierde una investigación ya confirmada.
- Una escritura retrasada no puede revertir un progreso más reciente.
- Un fallo de disco no se interpreta como guardado correcto.
- La captura nativa, sus contadores y filtros siguen dependiendo exclusivamente de Cobblemon.
- Los datos se mantienen aunque el jugador cambie el idioma del cliente.

**Límite actual:** estos puntos documentan la arquitectura confirmada y los requisitos de implementación; la fábrica, el backend, la sincronización y las pruebas de persistencia todavía no están implementados.

## Progreso personal independiente de la Pokédex física (15 de diciembre de 2026)

El progreso de investigación y la información desbloqueada pertenecen a cada jugador, identificados por su UUID, y nunca al objeto Pokédex ni a su inventario.

- Entregar, intercambiar, tirar, guardar en un cofre o recibir una Pokédex física no transfiere, copia, fusiona ni reinicia el progreso.
- Al abrir la Pokédex, cada jugador consulta exclusivamente sus propios datos persistidos en el servidor.
- Si A entrega su Pokédex a B, B ve su propio registro; A conserva el suyo aunque ya no tenga ese objeto.
- Si A recupera o consigue otra Pokédex, vuelve a ver su propio progreso, sin importar cuál sea el objeto.
- Dos jugadores pueden compartir equipo, objetos o mundo sin compartir descubrimientos, capturas ni datos de investigación.
- La propiedad del objeto no concede acceso a los datos de otro jugador. No debe existir una ruta de sincronización o carga que use el UUID del dueño anterior del objeto.
- El indicador de capturado continúa derivándose únicamente del registro nativo de captura de Cobblemon para el jugador actual; escaneo y captura siguen siendo estados independientes.

Pruebas obligatorias:
1. A escanea especies y formas; B recibe el objeto de A y no hereda nada.
2. B ya tiene progreso propio; recibir la Pokédex de A no lo reemplaza ni lo mezcla.
3. A entrega, pierde y recupera el objeto; su progreso permanece intacto.
4. A y B abren la Pokédex simultáneamente y reciben solo sus datos respectivos.
5. Reiniciar el servidor y volver a conectar conserva ambos progresos por UUID.

Esta regla es una propiedad del modelo de datos y de la autorización/sincronización del servidor, no una restricción visual del inventario.

## Capturas persistentes al mover Pokémon mediante la PC (15 de diciembre de 2026)

El estado de capturado representa un registro histórico del jugador: haber capturado esa especie y forma al menos una vez. No representa la ubicación ni la posesión actual de un ejemplar.

- Depositar un Pokémon en la PC no elimina su estado de capturado.
- Retirar de la PC un Pokémon que el jugador aún no tenía registrado debe reflejar su captura/obtención según el comportamiento nativo de Cobblemon; el mod no debe inventar ni falsificar una captura.
- Cambiar Pokémon entre equipo y PC no debe borrar ni intercambiar los registros de capturas ya obtenidos.
- Si el jugador guarda Charmander y retira Bulbasaur, ambos permanecen registrados como capturados después del cambio.
- El indicador de capturado no debe calcularse a partir del equipo actual, las cajas ocupadas, el Pokémon seleccionado ni la posesión momentánea de un ejemplar.
- El registro sigue siendo individual por jugador y por especie/forma exacta. Los movimientos de almacenamiento no deben copiar progreso entre jugadores ni desbloquear formas distintas.
- El progreso de escaneo también permanece independiente: mover o almacenar un Pokémon no borra un escaneo previo.

Verificación técnica pendiente antes de implementar: inspeccionar el flujo nativo de Cobblemon 1.7.3 al depositar/retirar Pokémon desde PC y confirmar en qué momento se registra la captura en la Pokédex nativa. La integración debe respetar ese flujo y no duplicarlo ni modificarlo. Añadir pruebas para depósito, retiro, cambio repetido entre cajas/equipo, reinicio y separación por UUID.

## Registro de capturas al intercambiar Pokémon entre jugadores (15 de diciembre de 2026)

Esta regla se refiere al intercambio jugador contra jugador de Cobblemon, no al movimiento entre equipo y PC.

Cuando un intercambio se completa correctamente:
- El jugador que entrega su Pokémon conserva para siempre su registro histórico de capturado para esa especie y forma.
- El jugador que recibe el Pokémon registra esa especie y forma como capturada, si todavía no la tenía registrada.
- El otro participante aplica la misma regla a su Pokémon recibido.
- Ningún registro histórico se elimina por entregar, intercambiar o dejar de poseer un ejemplar.
- Si el receptor ya tenía esa especie/forma registrada, el intercambio no duplica ni altera el progreso.
- La operación se aplica solo después de que Cobblemon confirme el intercambio completado; una solicitud rechazada, cancelada, expirada o fallida no concede capturas.
- Cada registro se escribe en el perfil UUID del jugador que recibió el Pokémon, usando la especie y forma reales del ejemplar transferido.
- No se debe copiar el historial del dueño anterior, transferir su progreso de escaneo ni atribuir el Pokémon recibido al jugador equivocado.
- Intercambiar una forma no marca automáticamente otras formas como capturadas.

Cobblemon dispone de intercambio entre jugadores: se inicia mirando al otro jugador y usando la interacción de intercambio; ambos ofrecen un Pokémon del equipo y confirman. La guía oficial actualmente publicada describe este flujo para Cobblemon 1.8.4; la existencia del intercambio es anterior y consta en el historial de Cobblemon. Para nuestro objetivo de Cobblemon 1.7.3, hay que verificar el punto exacto de integración en el JAR objetivo antes de implementar.

### Punto de integración verificado en el código oficial de Cobblemon 1.7.3

La etiqueta oficial `1.7.3` del repositorio de Cobblemon permite confirmar el flujo exacto:

- `CobblemonEvents.TRADE_EVENT_PRE` es un `CancelableObservable<TradeEvent.Pre>`; `TRADE_EVENT_POST` es un `EventObservable<TradeEvent.Post>`.
- `TradeEvent.Post` expone `tradeParticipant1`, `tradeParticipant1Pokemon`, `tradeParticipant2` y `tradeParticipant2Pokemon`. Cada participante expone su UUID; para el intercambio nativo entre jugadores, `PlayerTradeParticipant` conserva el `ServerPlayer`.
- En `TradeManager.performTrade(player1, pokemon1, player2, pokemon2)`, Cobblemon publica primero `TradeEvent.Pre(player1, pokemon2, player2, pokemon1)` dentro de `postThen`. Si el evento no cancela el intercambio, retira `pokemon1` de `player1` y `pokemon2` de `player2`, agrega `pokemon1` al equipo de `player2` y `pokemon2` al equipo de `player1`, aplica la lógica de evolución por intercambio y finalmente publica `TradeEvent.Post(player1, pokemon2, player2, pokemon1)`.
- Por tanto, en ambos eventos el Pokémon asociado al participante 1 es el que recibe el participante 1; el asociado al participante 2 es el que recibe el participante 2. **No invertir ni volver a intercambiar estos campos al procesar el evento.**
- `ActiveTrade.performTrade` llama a `TradeManager.performTrade` y después completa la transacción; la ruta de cancelación no publica `TRADE_EVENT_POST`. El evento posterior se publica después de mover los Pokémon y de intentar las evoluciones de intercambio.
- La integración debe escuchar únicamente `TRADE_EVENT_POST`, validar que ambos participantes corresponden a jugadores reales y registrar para cada UUID el Pokémon que ese participante recibió. La clave de especie/forma debe derivarse del Pokémon transferido real, no del nombre del jugador ni de la oferta previa.

Fuentes oficiales de la etiqueta 1.7.3: `TradeEvent.kt`, `CobblemonEvents.kt`, `TradeManager.kt`, `ActiveTrade.kt` y `TradeParticipant.kt` en el repositorio upstream. Esta es una verificación de código fuente oficial de la versión objetivo; aún falta compilar la integración y probarla dentro de Minecraft.

No registrar progreso desde la oferta ni desde la aceptación previa: únicamente desde `TRADE_EVENT_POST`.

Pruebas obligatorias:
1. A entrega Charmander a B y recibe Bulbasaur: A conserva Charmander y registra Bulbasaur; B conserva Bulbasaur y registra Charmander.
2. Repetir el intercambio no duplica ni revierte registros.
3. Si uno ya tenía registrada la especie/forma recibida, su progreso permanece intacto.
4. Si el intercambio se cancela o falla, ninguno obtiene capturas nuevas.
5. Las formas se registran de manera independiente.
6. Los datos se guardan por UUID y sobreviven desconexión/reinicio.



## Fuente de datos de combate de Cobblemon 1.7.3: Showdown incluido (15 de diciembre de 2026)

La inspección de los recursos de la etiqueta oficial `1.7.3` localizó estos archivos en el código upstream:

- `common/src/main/resources/data/cobblemon/showdown.zip`: archivo de datos de batalla empaquetado dentro de los recursos de Cobblemon.
- `common/src/main/resources/data/cobblemon/showdown.json`: metadato oficial que declara `showdownVersion: "16"` (raw: https://gitlab.com/cable-mc/cobblemon/-/raw/1.7.3/common/src/main/resources/data/cobblemon/showdown.json).
- Recurso ZIP oficial de la etiqueta: https://gitlab.com/cable-mc/cobblemon/-/blob/1.7.3/common/src/main/resources/data/cobblemon/showdown.zip.

### Consecuencia técnica

La fuente que debemos investigar primero para la efectividad de tipos no es una tabla manual ni una copia de una wiki: es el paquete de datos Showdown que Cobblemon 1.7.3 incorpora para su sistema de combate. Esto permite orientar la implementación hacia los mismos datos de combate de la versión objetivo y evita asumir que una tabla externa o la documentación de Cobblemon 1.8.4 es idéntica.

### Límite de verificación

- La ruta del ZIP y el metadato de versión 16 están identificados en la etiqueta oficial 1.7.3.
- Aún falta extraer e inspeccionar el contenido exacto del ZIP desde el JAR Fabric remapeado `kF7CvxTo`, localizar el recurso de tabla de tipos y verificar su estructura/codificación.
- La documentación de la tabla oficial disponible actualmente declara que fue comprobada con Cobblemon 1.8.4; no se usará como sustituto de la comprobación 1.7.3.
- Se amplió el workflow de diagnóstico para extraer `data/cobblemon/showdown.zip` del JAR y buscar sus recursos `typechart`. El resultado de esa ejecución todavía está pendiente.

**Estado:** origen de los datos de combate identificado en upstream 1.7.3; tabla concreta, ruta interna y formato de efectividad pendientes de inspección binaria. No se ha implementado aún el cálculo.