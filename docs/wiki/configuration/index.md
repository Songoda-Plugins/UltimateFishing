---
title: Configuration
description: Tune UltimateFishing rarity values, bait, economy, AFK challenges, and tournament rewards.
order: 2
categoryOrder: 1
---

# UltimateFishing configuration

UltimateFishing separates fishing rules into files in `plugins/UltimateFishing/`.

## General settings: `config.yml`

The `Main` section controls critical-cast chance and cooldown, critical-drop multiplier, bite sound, rarity behavior, bait display on rods, and the economy provider. The `AFK` section controls challenge triggers and the mobs used by those challenges. `Interfaces` controls menu materials, and `System.Language Mode` selects the language file.

## Fish sizes: `rarity.yml`

Each rarity entry configures its color, chance, weight, extra health, sell price, broadcast behavior, lure-chance adjustment, and tournament value. The shipped entries are Tiny, Normal, Large, and Huge. Tune both sell prices and tournament values to match the rest of your server economy.

## Bait: `bait.yml`

Bait entries define the item material and display settings, uses, valid target rarities, sell price, bonus chance, and critical chance. For example, a bait that only targets Large fish will not be useful for other rarity tiers; check `Target` when players report that a bait is not being consumed as expected.

## Tournaments: `tournament.yml`

The tournament section controls whether events are enabled, the minimum player count, default duration, countdown, automatic start interval, and reward choices for each place. Review reward types and item amounts before enabling automatic tournaments.

## Menus and language

The `gui/` directory contains menu layouts for settings, selling, bait shop, and leaderboards. `lang.yml` controls player-facing text. Keep a copy of customized files before an update, then compare them with the new defaults.
