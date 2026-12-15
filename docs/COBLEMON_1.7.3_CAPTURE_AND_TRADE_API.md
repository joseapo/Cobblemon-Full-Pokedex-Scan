# Cobblemon 1.7.3 — Capture and native player trade integration

## Verification target

The integration is checked against the Cobblemon 1.7.3 source mirror at
`MayIHaveK/cobblemon-1.7.3`, not against a newer Cobblemon release.

Relevant source files:

- `CobblemonEvents.kt`
- `pokemon/PokemonCapturedEvent.kt`
- `pokemon/TradeEvent.kt`
- `trade/TradeParticipant.kt`
- `trade/TradeManager.kt`
- `trade/ActiveTrade.kt`
- `entity/pokeball/EmptyPokeBallEntity.kt`
- `pokemon/Pokemon.kt`

## Successful capture

Cobblemon 1.7.3 declares:

- `CobblemonEvents.POKEMON_CAPTURED` as an `EventObservable<PokemonCapturedEvent>`.
- `PokemonCapturedEvent.pokemon` as the captured `Pokemon`.
- `PokemonCapturedEvent.player` as the capturing `ServerPlayer`.
- `PokemonCapturedEvent.pokeBallEntity` as the Poké Ball entity.

The source flow in `EmptyPokeBallEntity` emits `POKEMON_CAPTURED` only in the successful capture branch, after adding the captured Pokémon to the player's party. Failed captures take the break-free path and do not emit this event.

The handler therefore listens to `POKEMON_CAPTURED`; it does not listen to a throw, hit, catch-rate calculation, or capture-calculation event. Those earlier events do not prove that a capture succeeded.

The key is built from the captured Pokémon's actual `species` and `form`, not from display names or apparent disguise data.

## Native player-to-player trade

Cobblemon 1.7.3 declares:

- `CobblemonEvents.TRADE_EVENT_PRE` as cancelable.
- `CobblemonEvents.TRADE_EVENT_POST` as a non-cancelable post event.
- `TradeEvent.Post` fields:
  - `tradeParticipant1`
  - `tradeParticipant1Pokemon`
  - `tradeParticipant2`
  - `tradeParticipant2Pokemon`

The exact direction is important. `TradeManager.performTrade(player1, pokemon1, player2, pokemon2)` removes `pokemon1` from participant 1 and `pokemon2` from participant 2, then adds `pokemon1` to participant 2 and `pokemon2` to participant 1. It posts the Post event with:

`TradeEvent.Post(player1, pokemon2, player2, pokemon1)`

Therefore:

- `tradeParticipant1Pokemon` is the Pokémon received by participant 1.
- `tradeParticipant2Pokemon` is the Pokémon received by participant 2.

Do not invert these fields again.

The handler listens only to `TRADE_EVENT_POST`. A cancelled Pre event prevents the trade operation and therefore never reaches this post event. A trade that does not complete also produces no post event.

Only `PlayerTradeParticipant` is accepted by the add-on. Other `TradeParticipant` implementations, including Cobblemon's `DummyTradeParticipant`, are ignored. The handler verifies the participant's player UUID before updating that player's record.

## Progress rules applied

- Capture records the captured Pokémon as historically caught for the capturing player's UUID.
- A completed player trade records the Pokémon received by each real player for that player's UUID.
- Giving away a Pokémon never removes its previous owner's caught history.
- Receiving a Pokémon does not transfer scan history.
- Repeated capture/receipt of the same species and form is idempotent.
- Actual species ID plus internal form name are used as stable keys.
- Each changed record is saved immediately. A failed write remains dirty in the UUID repository and can be retried by its autosave/shutdown path.
- No native Cobblemon Pokédex caught flags, counters, filters, or records are modified.

## Current implementation boundary

`PokemonResearchKey.from(Pokemon)` reads the actual Pokémon species resource identifier and actual form's internal name. The scan-specific factory continues to use `PokedexEntityData.getApparentSpecies()` and `getApparentForm()` so disguise-aware scan presentation is preserved.

`PokemonAcquisitionEventHandler` subscribes to the successful capture and post-trade events. This is compile-time/source integration; actual in-game behavior still requires a server test with successful and failed captures, completed and cancelled trades, both players online, and save/restart verification.
