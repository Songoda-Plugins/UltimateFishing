---
title: Getting Started
description: Install UltimateFishing, check economy hooks, and use the fishing menus and commands.
order: 1
categoryOrder: 1
---

# Install UltimateFishing

1. For the v4 rewrite, use Paper or Purpur running Minecraft 1.18.2 or newer. Java 17 is the plugin minimum, but newer Minecraft releases may require a newer Java runtime. Folia support is declared for Folia releases. The marketplace page describes the published release and can have a different compatibility range: [UltimateFishing marketplace page](https://songoda-reborn.com/plugins/ultimatefishing).
2. Place the plugin JAR in the server's `plugins` directory and start the server.
3. Review the generated configuration files in `plugins/UltimateFishing/` before enabling custom rarity, bait, or tournament rewards.
4. If fishing should pay out currency, install and configure a supported economy provider such as Vault, PlayerPoints, or Reserve.

The root command is `/uf`, with `/ultimatefishing` as an alias. The base command displays help. Players can open the fish-selling menu with `/uf sell`, sell eligible fish in their inventory with `/uf sellall`, open the bait shop with `/uf baitshop`, and view the leaderboard with `/uf leaderboard`.

See [Commands and permissions](commands-and-permissions.md) for the full command list and required permission nodes.

## Useful staff commands

- `/uf give <player> <bait> [amount]` gives a configured bait type.
- `/uf tournament` opens tournament information; `/uf tournament top` and `/uf tournament leaderboard` show tournament standings.
- `/uf tournament start [name ...] [duration]` starts a tournament, and `/uf tournament stop` ends it. If you supply a duration, put it last. Bare numbers mean seconds; `s`, `m`, `h`, and `d` suffixes are also accepted. If omitted, the configured default duration is used.
- `/uf settings` opens the settings menu. `/uf reload` reloads plugin configuration, and `/uf resetplayer <player>` resets that player's fishing record.

See the command permission nodes in `plugin.yml` or the [configuration guide](../configuration/index.md) before granting staff access.
