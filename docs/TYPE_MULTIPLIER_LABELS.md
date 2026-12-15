# Type effectiveness multiplier labels

## Product requirement

Every type-effectiveness multiplier shown in the Pokédex must include a short, plain-language explanation. A symbol alone is not sufficient: a player who is new to Pokémon must be able to understand the result without looking it up elsewhere.

These labels describe **damage received by the Pokémon**. They are not probabilities, percentages of success, or attack power values.

| Multiplier | Spanish label | Meaning |
| --- | --- | --- |
| `0×` | No recibe daño | This attack type deals no damage to the Pokémon. |
| `¼×` | Recibe una cuarta parte del daño | The Pokémon receives 25% of normal damage. |
| `½×` | Recibe la mitad del daño | The Pokémon receives 50% of normal damage. |
| `1×` | Recibe daño normal | The Pokémon receives 100% of normal damage. |
| `2×` | Recibe el doble de daño | The Pokémon receives 200% of normal damage. |
| `4×` | Recibe cuatro veces el daño | The Pokémon receives 400% of normal damage. |

## Presentation rules

- Show the multiplier and its explanation together, either inline or as a short subtitle/tooltip.
- Keep the explanation short and literal; avoid relying only on labels such as “weak”, “resistant”, or “immune”.
- Localize all labels through translation keys. Spanish and English must be supported initially; adding another language must not require changing saved data or calculation logic.
- The numeric multiplier and calculation are language-independent. Localization changes only the visible text.
- Do not rely on color alone. Keep the multiplier text and explanation readable without color perception.
- Keep defensive damage received separate from offensive attack effectiveness.
- When dual types are involved, calculate the combined multiplier first, then display the matching explanation.

## English localization draft

| Multiplier | English label |
| --- | --- |
| `0×` | Takes no damage |
| `¼×` | Takes one quarter damage |
| `½×` | Takes half damage |
| `1×` | Takes normal damage |
| `2×` | Takes double damage |
| `4×` | Takes four times the damage |

## Acceptance checks

1. Every displayed multiplier has an understandable explanation.
2. The explanation matches the actual combined multiplier, including dual-type interactions.
3. Switching between Spanish and English changes labels only; it does not alter the multiplier, Pokémon data, or player progress.
4. A player unfamiliar with Pokémon can understand what `0×`, `½×`, `2×`, and the other values mean without an external lookup.
5. The UI does not use color as the only indication of a weakness, resistance, or immunity.

**Status:** accepted product/UI requirement; translation keys and UI have not yet been implemented. The authoritative Cobblemon 1.7.3 type-data source still needs binary/dependency verification before implementation.
