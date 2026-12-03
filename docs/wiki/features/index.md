---
title: Fishing Features
description: Balance UltimateFishing rarity catches, bait, selling, player statistics, and tournaments.
order: 3
categoryOrder: 1
---

# UltimateFishing features

## Fish rarity and selling

Fish are assigned a rarity configured in `rarity.yml`. Each rarity can have its own sale value, extra health, broadcast setting, and tournament score. The `/uf sell` menu lets a player review fish before selling; `/uf sellall` sells eligible fish in the player's storage inventory.

## Bait and critical catches

Pick up the bait stack in your inventory, then left- or right-click the rod. Each click consumes one bait and adds its configured charges.

`bait.yml` defines bait uses, target rarities, and bonus or critical chances. The general config controls critical-cast chance, cooldown, expiration, and the extra drop multiplier. Adjust these values together so bait bonuses do not outpace the server's intended progression.

## Player records and leaderboards

UltimateFishing tracks caught-fish statistics and exposes the leaderboard menu through `/uf leaderboard`. The records are persistent, so players can continue their progression across server restarts.

## Fishing tournaments

Tournaments use duration, countdown, minimum players, and reward settings from `tournament.yml`. Players can inspect standings with `/uf tournament top` or `/uf tournament leaderboard`; staff can start or stop an event with the matching tournament subcommands.
