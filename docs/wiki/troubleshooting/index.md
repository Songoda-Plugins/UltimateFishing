---
title: Troubleshooting
description: Check UltimateFishing economy hooks, bait targets, rarity rules, and tournament settings.
order: 4
categoryOrder: 1
---

# Troubleshoot UltimateFishing

## Selling does not deposit currency

Confirm that a supported economy provider is installed and enabled. Check the provider selected in `config.yml` and the server startup log for a successful hook. If the deposit fails, the plugin restores the fish items it removed from the inventory.

## A bait does not apply to a fish

Check the bait's `Target` list in `bait.yml` and confirm the fish rarity is enabled in `rarity.yml`. Also review `Uses`, `Bonus Chance`, and `Critical Chance` for that bait.

## An automatic tournament does not start

Confirm tournaments are enabled, the online player count reaches `Minimum Players`, and auto-start is enabled in `tournament.yml`. Check the configured min/max start interval and the server log after `/uf reload`.

## A leaderboard or record looks stale

Use `/uf leaderboard` to open the current board and verify that the player has a recorded catch. Staff can use `/uf resetplayer <player>` to reset a player's stored record; this action is destructive to that record.
