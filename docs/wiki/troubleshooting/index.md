---
title: "Troubleshooting"
description: "Fix UltimateFishing sales, bait application, missing rarities, and automatic tournaments."
order: 4
categoryOrder: 4
---

# Troubleshoot UltimateFishing

## Fish sales fail

Check `Main.Economy` in `config.yml` and make sure that provider is running. Vault also needs an economy plugin. A failed deposit leaves the fish unsold. PlayerPoints uses whole points, so fractional amounts are rounded up.

## Bait will not go on a rod

Pick up the bait with your cursor and click the rod. Check `Main.Bait On Rod` if the rod has a custom name, lore, or enchantments. Use the same bait type to top up a rod that still has charges.

## Catches have no rarity

Check `Main.Fish Rarity`, `Main.No Bait No Rarity`, and the player's `ultimatefishing.use` and `ultimatefishing.fish.<rarity>` permissions. The bait's `Target` list affects the bonus, not whether a catch can use up a charge.

## Automatic tournaments are not starting

In `tournament.yml`, check `Tournament.Enabled`, `Tournament.Auto Start.Enabled`, and `Minimum Players`. Restart after changing auto-start settings, then wait for the configured interval.
