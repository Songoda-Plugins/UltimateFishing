---
title: "UltimateFishing v4 API migration"
description: "Breaking Java API changes for UltimateFishing v4 integrations."
order: 5
categoryOrder: 5
---

# UltimateFishing v4 API migration

UltimateFishing 4.0 is a major rewrite. Third-party plugins compiled against the legacy API need source changes and a
rebuild against the v4 API module.

## Package changes

Public contracts now live under `com.songoda.ultimatefishing.api`, grouped by feature. For example, bait contracts are
in `com.songoda.ultimatefishing.api.bait`, and the lootables contract is in
`com.songoda.ultimatefishing.api.lootables`. Plugin implementations are internal and are not part of the public API.

## Changed contracts

- `LootablesManager` no longer exposes SongodaCore's `LootManager` or `createDefaultLootables()`. V4 loads JSON tables
  from `plugins/UltimateFishing/lootables/`; use `load()` to reload them and `getDrops()` to roll configured loot.
- Bait instances are immutable through the API. Legacy setters for material, sell price, uses, chance bonus, critical
  chance, and target rarities are gone. Change those values in `bait.yml`, then reload the plugin.
- `Rarity` is an immutable record with record accessors, rather than a mutable JavaBean. Update calls such as
  `getRarity()` to `rarity()` and `getWeight()` to `weight()`.
- `FishingPlayer.getScore()` now takes a `RarityManager`, so score calculation uses the active rarity weights.

The v4 gameplay commands and configurable GUI flow are documented in [Getting started](../getting-started/index.md)
and [Fishing features](../features/index.md). This page covers Java API changes only.
