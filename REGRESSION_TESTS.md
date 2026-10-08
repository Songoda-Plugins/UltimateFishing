# UltimateFishing Manual Regression Test Checklist

Command root: `/uf` (alias `/UltimateFishing`)

Feature map source: read-only legacy tree `../UltimateFishingLegacy`. Keep each case aligned with that source and add a case for every unrepresented legacy command, listener, GUI, config or stored-data path.

## Test setup

- [ ] Use a disposable **Paper or Folia** server on the project's declared supported version. Spigot is not a supported target.
- [ ] Install the exact candidate JAR and required dependencies. Record server version, plugin version/commit and dependency versions below.
- [ ] Have one operator and two ordinary test accounts. Prepare disposable worlds and backup the test server before migration/destructive cases.
- [ ] Keep server console visible. For every step below, run the command/action, compare the expected result, and record pass/fail plus any console error.

## Startup and command smoke test

- [ ] Start the server from a cold stop. Verify the plugin is enabled, all intended command roots register, default files are created, and there is no startup exception.
- [ ] As operator, run the root command shown below and its listed alias. Verify they reach the same help/status screen and no unknown-command error appears.
- [ ] Use tab completion to visit every registered subcommand, then run its success path and one invalid/unauthorized path. Verify the result matches the legacy behavior and permissions.
- [ ] Run the plugin's reload command after changing one harmless setting. Verify the new value takes effect and existing player/plugin data remains unchanged.

## Feature-by-feature manual cases

- [ ] 1. Run `/uf`; verify help. Open bait shop, sell GUI, leaderboard and settings screens; verify each shows configured data and close/cancel leaves inventory unchanged. From sell GUI, use the permission-gated bait-shop item and its back item; verify the sell GUI reopens and unspent items return.
- [ ] 1a. Check each leaderboard page: verify rarity weights are listed and each player head shows score plus caught counts for every configured rarity.
- [ ] 2. Fish with each configured rod/bait combination in valid and invalid water/biome/world conditions; verify catch eligibility, rarity, item metadata and chance.
- [ ] 2a. Edit `lootables/normal.json` with representative legacy item, child-loot, command, XP, chance, enchantment, burned-material, amount and looting settings. Reload and verify each configured outcome. On a fresh install, verify the legacy NORMAL defaults are created; on an existing install, verify a customized table is never overwritten.
- [ ] 3. Sell one fish with `/uf sell` and all eligible fish with `/uf sellall`; verify the per-rarity price list, live sell total, excluded items, permissions, full inventory, failed economy transactions retain the fish, and balances using Vault, PlayerPoints, or Reserve.
- [ ] 3a. Place non-fish items in the sell GUI, fill the player's inventory before closing, and verify all remaining items return or drop at the player without loss or duplication.
- [ ] 4. Start a tournament with `/uf tournament start`, catch valid fish, inspect leaderboard pages/top results, then stop it; verify scoring, tie rules and prize payout. With no active tournament, run `/uf tournament` and verify the localized command help is shown.
- [ ] 5. Test reset-player, bait give, reload and settings commands; verify target-only reset, saved economy/AFK mob settings and no lost player stats. For `/uf give`, verify offline player, unknown bait, invalid amount, amount completion (`1`, `2`, `3`), full-inventory overflow drops, and that recipient inventory/messages stay on the recipient's region.
- [ ] 6. Test online/offline player stats, server restart during tournament and tournament end; verify persistence and no duplicate prize.
- [ ] 7. Try unsupported bait, empty loot table, no economy provider and denied permission; verify no item/currency loss or unhandled error.
- [ ] On Folia, fish in regions that are separated by region boundaries; verify bait particles, caught-item drops, broadcasts, and AFK challenge mobs are dispatched safely.
- [ ] On Folia, run tournament countdown/end/rewards while participants occupy different regions; verify each reward is delivered once and shutdown cancels timers.

## Final legacy coverage sweep

### Cases added by the final ownership and migration review

- Cast with baited rods in both hands; change hotbar selection before reeling. Only the casting rod should consume bait, and normal durability damage must not prevent consumption.
- Upgrade rods/bait using old NBT or invisible lore. Verify bait identity, used/max counters, custom lore, replenishment with custom lore disabled, and exhaustion after restart.
- Upgrade custom interface glass/back/next materials. Verify GUI files receive those values once, backups exist, and modern GUI customizations remain intact.
- Move leaderboard navigation buttons in YAML and set permission conditions/left/right actions. Verify positions, visibility and actions after reload.
- Shift items into the sell GUI, double-click and drag across its frame, and close with a full player inventory. Verify decorative items cannot be taken and input items are returned exactly once.
- Finish a tournament while catches occur in other regions, then wait for its automatic restart. Verify frozen standings, one restart, one reward per winner and a failure message when the economy rejects a payment.

- [ ] Compare every command, alias, permission and tab-completion branch in the legacy command classes and `plugin.yml` with the procedures above.
- [ ] Compare every legacy listener/event, scheduled task, GUI screen/action, config/default, soft dependency, API/event and persistence/migration path; add a concrete action + expected result for each untested branch.
- [ ] For migration cases, use a copy of real legacy data. Verify backup, record/item counts and relationships, repeat migration, and confirm a second run changes nothing.
- [ ] Restart after each persisted feature family and repeat its read path. Verify saved state appears once and no items/rewards/claims are duplicated.
- [ ] Record failures with steps to reproduce, expected/actual result, server/plugin versions and relevant console output. Leave a failed item unchecked until fixed and rerun.

## Run record

| Field | Value |
| --- | --- |
| Paper version |  |
| Plugin version / commit |  |
| Dependencies used |  |
| Tester / date |  |
| Server startup result |  |
| Outstanding failures |  |

