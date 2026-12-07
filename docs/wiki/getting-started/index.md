---
title: "Getting Started"
description: "Install UltimateFishing, set up an economy, and give players access."
order: 1
categoryOrder: 1
---

# Install UltimateFishing

1. Check the [marketplace release notes](https://songoda-reborn.com/plugins/ultimatefishing) for the build you plan to use. The v4 release has been startup-tested on Paper 1.18.2 (Java 17), Paper 1.21.11, Folia 26.1.2, and Purpur 26.3. Use the Java version required by your server.
2. Put the JAR in `plugins/` and start the server. If upgrading from v3, back up `plugins/UltimateFishing/` and your catch database first.
3. To enable paid bait and fish sales, install Vault with a compatible economy plugin, PlayerPoints, or Reserve. Set `Main.Economy` in `plugins/UltimateFishing/config.yml` to `Vault`, `PlayerPoints`, or `Reserve`.
4. Grant `ultimatefishing.use` and the rarity nodes you want players to use, such as `ultimatefishing.fish.normal`. Grant the menu permissions separately.

## Upgrading from SQLite

v4 cannot open SQLite. Back up your server data and use a compatible UltimateFishing 3.x build with its SQLite-to-H2 converter on a copy. Verify that your old catches show up in H2 before upgrading to v4. Do not just change the database type to H2; that can point the plugin at an empty database.

Try `/uf` for help. Use [Commands and permissions](commands-and-permissions.md) to set up player and staff access, then check [Configuration](../configuration/index.md) to tune your catches.
