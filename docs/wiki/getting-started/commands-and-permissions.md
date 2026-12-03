---
title: "UltimateFishing Commands and Permissions"
description: "Find UltimateFishing commands, permission nodes, and the tournament duration format for Minecraft servers."
order: 2
categoryOrder: 1
hidden: false
---

# UltimateFishing commands and permissions

Run commands through `/uf` or its alias `/ultimatefishing`. A permission is required for each subcommand listed below. The base command shows the help message and has no command-specific permission annotation.

## Player commands

| Command | What it does | Permission |
| --- | --- | --- |
| `/uf sell` | Opens the fish-selling menu. | `ultimatefishing.sell` |
| `/uf sellall` | Sells eligible fish from the player's storage inventory using configured rarity values. A working economy hook is required. | `ultimatefishing.sellall` |
| `/uf baitshop` | Opens the bait shop. | `ultimatefishing.baitshop` |
| `/uf leaderboard` | Opens the catch leaderboard. | `ultimatefishing.leaderboard` |
| `/uf tournament` | Shows tournament status and help. | `ultimatefishing.tournament` |
| `/uf tournament top` / `/uf tournament leaderboard` | Shows tournament standings. | `ultimatefishing.tournament` |

## Staff commands

| Command | What it does | Permission |
| --- | --- | --- |
| `/uf give <player> <bait> [amount]` | Gives a configured bait item to an online player. Use the configured name, such as `Super Worms`, or its unambiguous underscore alias. The amount defaults to 1. | `ultimatefishing.give` |
| `/uf resetplayer <player>` | Resets a player's saved fishing record. | `ultimatefishing.resetplayer` |
| `/uf settings` | Opens the plugin settings menu. | `ultimatefishing.admin` |
| `/uf reload` | Reloads plugin configuration. | `ultimatefishing.admin` |
| `/uf tournament start [name ...] [duration]` | Starts a tournament. If a duration is supplied, it must be the final argument. | `ultimatefishing.tournament.start` |
| `/uf tournament stop` | Stops the active tournament. | `ultimatefishing.tournament.stop` |

Tournament durations accept a bare number of seconds or a number with an `s`, `m`, `h`, or `d` suffix. For example, `/uf tournament start 15m` starts a 15-minute event, while `/uf tournament start Weekend finals 15m` uses `Weekend finals` as its name. If duration is omitted, the configured default is used. Tournament commands require tournaments to be enabled in `tournament.yml`.

## Permission defaults

In the plugin descriptor, command permissions default to operator access except `ultimatefishing.tournament`, which defaults to `true`. The `ultimatefishing.admin` node includes `ultimatefishing.resetplayer`. The `ultimatefishing.*` node inherits the listed plugin permissions and defaults to operators. Grant only the nodes your players need, and check the `plugin.yml` for the version you install.

The descriptor also declares `ultimatefishing.use` and `ultimatefishing.fish.*` for fishing behavior. See the [configuration guide](../configuration/index.md) for rarity, bait, and tournament settings.
