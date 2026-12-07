---
title: "Configuration"
description: "Tune fish rarities, bait, economy, loot tables, and tournament rewards."
order: 2
categoryOrder: 2
---

# Configure UltimateFishing

Find these files in `plugins/UltimateFishing/`.

| File | What to change |
| --- | --- |
| `config.yml` | `Main.Fish Rarity` turns rarity rolls on or off. With `Main.No Bait No Rarity` on, unbaited catches keep their vanilla loot. Set the currency provider with `Main.Economy`. |
| `rarity.yml` | Set each rarity's chance, sale price, and tournament points. The default sizes are Tiny, Normal, Large, and Huge. |
| `bait.yml` | Set uses, price, and chance bonuses. `Target` picks the rarities that get the bonus; other rarities can still turn up. |
| `lootables/` | Edit `lootables/normal.json` to change what fishing can drop. |
| `gui/` and `lang.yml` | Customize menu layouts and player-facing messages. |

## Tournament settings

In `tournament.yml`, `Default Duration` and `Countdown Duration` are seconds. The `Auto Start` min and max intervals are minutes. Each prize can use `ECONOMY`, `ITEM`, or `BOTH`. Write item rewards as `MATERIAL:amount`, for example `DIAMOND:5`.

Use `/uf reload` after editing configuration or loot tables. Restart the server after changing the automatic tournament schedule. Before restarting, let any offline winners collect queued item prizes.
