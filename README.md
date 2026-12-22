# Shared Discounts

Villager discounts are pooled between all players, and cures stack.

- Every cure of a villager counts towards one shared discount, whoever does it: 25% off after one cure, 50% after two, 75% after three.
- A fresh cure's small temporary bonus and trading discounts work as in vanilla, but are pooled up to vanilla's limit for one player. They come off on top of the percentage.
- The discount applies to everyone, including players who were offline or join later.
- Penalties for hurting or killing villagers, iron golem hostility, and Hero of the Village stay per-player.
- Works on existing worlds, and removing the mod restores vanilla prices.

## Install

Minecraft 26.3 or newer. The same jar works on Fabric and NeoForge, with no other mods needed.
Put it in `mods` on the server, or on the host's game for singleplayer and LAN. Other players don't need it.

## Configure

`config/shared_discounts.properties` is created the first time a world or server starts.

| Setting | Default | Meaning |
|---|---|---|
| `max_cures` | `3` | How many cures of the same villager reach the maximum discount. |
| `max_discount` | `75` | The permanent discount at that point, in percent of the base price (0 to 100). Each cure adds an equal share. |

Run `/reload` to apply changes.

## Build

JDK 25, then `./gradlew build`. The jar is written to `build/libs`.
