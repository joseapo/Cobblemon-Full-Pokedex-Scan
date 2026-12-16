# Starter kit (Cobblemon 1.7.3)

By default, after a successful native starter selection the server grants one red Pokédex (unless any Cobblemon Pokédex is already in the player's inventory), five normal Poké Balls and five bread. Pokédex research and capture state remain independent of this grant. No reward is given simply on joining or dying. An existing player's previously selected starter does not trigger a retroactive grant. The Trainer Card is deliberately not included, as it belongs to an optional trainer mod and may be an adventure reward.

## Configuration

The mod creates `config/cobblemon_full_pokedex_scan-starter-kit.properties` on launch. Edit with Minecraft/server closed and restart.

```properties
enabled=true
givePokedex=true
pokeBalls=5
bread=5
```

For Dreams & Nightmares, where the doctor hands out a Pokédex through an introductory quest, use `givePokedex=false`. Leave the other values unchanged if you still want the five Poké Balls and five bread. Set `enabled=false` to disable all gifts; set either count to zero to omit that item (valid range 0–64). Malformed configuration disables only starter rewards with an error in the log; it cannot prevent research from loading. Changes do not re-grant an already claimed kit or delete inventory items.

Claim records live under the world save at `data/cobblemon_full_pokedex_scan/starter_kit_claims/<uuid>.claimed`. The claim is made before inventory delivery so reconnections, repeated events and restarts cannot duplicate it. A full inventory follows the ordinary Minecraft offer-or-drop behavior; an abrupt crash between the durable claim and delivery cannot guarantee recovery of the items. Do not delete claims to give replacements; use normal gameplay/admin tools.

Manual acceptance: choose a starter on a fresh world; verify the three items arrive immediately afterward. Rejoin, die, change dimensions and restart; the kit is not delivered again. Repeat as another player and in another world; each is eligible. If the starter choice is cancelled, no kit is granted. Test while already carrying a Pokédex of another color; only balls and bread are added. Verify the mod preserves existing scan/known/caught progress.
