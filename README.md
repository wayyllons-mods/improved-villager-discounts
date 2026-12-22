# Improved Villager Discounts

Curing a zombie villager gives every player a percentage discount, and cures stack.

- Every cure of a villager counts towards one shared discount, whoever does it: 25% off after one cure, 50% after two, 75% after three.
- Never worse than vanilla: where vanilla's flat discount for one cure is cheaper, that is used instead.
- The discount applies to everyone, including players who were offline or join later.
- A fresh cure's small temporary bonus and trading discounts work as in vanilla, but are pooled up to vanilla's limit for one player. They come off on top.
- Penalties for hurting or killing villagers, iron golem hostility, and Hero of the Village stay per-player.
- Works on existing worlds, and removing the mod restores vanilla prices.

Permanent prices with the default settings:

| Trade | No cure | 1 cure | 2 cures | 3 cures | Vanilla, any number of cures |
|---|---|---|---|---|---|
| Enchanted book, 64 emeralds | 64 | 44 | 32 | 16 | 44 |
| Enchanted book, 38 emeralds | 38 | 18 | 18 | 10 | 18 |
| Bookshelf | 9 | 4 | 4 | 3 | 4 |
| Sticks per emerald | 32 | 24 | 16 | 8 | 27 |

## Install

Minecraft 26.3 or newer. The same jar works on Fabric and NeoForge, with no other mods needed.
Put it in `mods` on the server, or on the host's game for singleplayer and LAN. Other players don't need it.

## Configure

`config/improved_villager_discounts.properties` is created the first time a world or server starts.

| Setting | Default | Meaning |
|---|---|---|
| `max_cures` | `3` | How many cures of the same villager reach the maximum discount. |
| `max_discount` | `75` | The permanent discount at that point, in percent of the base price (0 to 100). Each cure adds an equal share. |
| `use_lowest_price` | `true` | Each trade uses whichever is cheaper, the percentage or vanilla's flat discount for one cure. `false` always uses the percentage. |

Run `/reload` to apply changes.

## Build

JDK 25, then `./gradlew build`. The jar is written to `build/libs`.
