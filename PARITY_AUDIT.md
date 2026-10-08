# UltimateFishing completed code inventory

Scope: current API/Plugin modules compared with UltimateFishingLegacy/src/main. This records source and build verification. Manual Paper/Folia and economy-provider testing belongs to the user.

| Surface | Resolved code evidence |
| --- | --- |
| Folia scheduling | Region/global dispatch uses SongodaCore SchedulerUtils. Native entity timers retain retirement callbacks; positive delays, retired handles and shutdown are handled. Caught-entity work runs immediately when owned or dispatches to that entity. GUI rendering/navigation/closing and target inventories/rewards use entity schedulers. |
| Fishing events | Casting hand/slot, including offhand, is retained. Deferred bait use verifies the rod while allowing vanilla durability changes. Critical cooldown/expiry/multiplied drops, bell, AFK thresholds/mobs, broadcasts, trajectories, command and XP drops are ported. Quit clears session state. |
| Bait and rarity | Defaults and permission-filtered rarity selection remain. Reload publishes immutable lookup lists. Legacy NBT and invisible-lore bait identifiers/counters import into PDC. Own bait lore permits replenishment with custom lore disabled. Fish-only lookup prevents selling arbitrary lore-bearing items. |
| Sell GUI | Input-only valuation/removal/returns, economy failure retention, overflow and live totals remain. Shift insertion targets input slots; decorative slots, double-click collection and protected drags are guarded. Close clears returned items. |
| Other GUIs | Injected components use YAML beans, configured positions/materials/text, left/right actions and permission conditions. Leaderboard navigation coordinates, rarity weights/catch counts, persisted settings, bait purchases and sell/back navigation are implemented. |
| Tournament | Waiting/countdown/active/ended states, announcements, auto entry, points, standings and economy/item prizes remain. Catch/finish synchronization and detached standings freeze winner order. Natural/forced finish schedules one next tournament; shutdown prevents restart. Payment failures are localized and logged. |
| Commands | One annotated class exposes uf/ultimatefishing, sell/sellall, baitshop, leaderboard, give, reload, resetplayer, settings and tournament start/stop/info/top/leaderboard. Permissions and player/bait/amount/duration completion are present. No legacy onCommand/CommandExecutor remains. |
| API/components | Service contracts, bait/rarity/player/tournament types and drops live in API. UltimateFishingApi injects five static services. Manager implementations and GUIs are components; consumers inject contracts. Bootstrap manager getters and static Settings facade are removed. |
| Config/migration | YAML beans manage resources and reload registration. Existing settings/locale/GUI-text migrations remain. Legacy glass/back/next materials import once into GUI files with backups and preservation of modern customizations. |
| Loot tables | Existing JSON/default NORMAL table and fixtures remain: child rolls, chance/enchantment overrides, item metadata/enchantments, looting, materials, commands and XP. Reload publishes a complete table map. |
| Durable catches | Actual legacy prefixed SQL/SQLite caught rows and players.yml load/save/reset paths remain. SQL imports read/back up before applying counters. Catch/reset/save are synchronized; player-file replacement uses a temporary file and atomic move where supported. |
| Auxiliary/providers | Cancelled inventory clicks cannot attach bait. Food bonuses use the consumed item, including offhand. Furnace metadata and bait placement protection remain. Vault/Reserve/PlayerPoints retain failure checks; negative/non-finite amounts are rejected. |

## Build evidence

2026-10-01 08:36:59 +02:00: clean offline reactor package exited 0. Two focused GUI-style migration checks passed with zero failures/errors/skips. Earlier migration/loot tests remain and were not rerun routinely.

Artifact: UltimateFishing-Plugin/target/UltimateFishing-1.0.0-SNAPSHOT.jar. Inspected descriptor declares UltimateFishing, API 1.21 and folia-supported: true. JAR contains API/implementations, item/style migrations, GUI resources, SQLite JDBC, relocated Gson and com/songoda/ultimatefishing/core/vortexcore/compatibility/folia/SchedulerUtils.class.

Temporary refactor script and empty source directories removed. No known inventory item above remains open in code. Manual checks remain in REGRESSION_TESTS.md.

## Follow-up verification (2026-10-01)

Fresh `mvn clean compile -DskipServerCopy=true` passed for the full API/Plugin reactor. `mvn package -DskipTests -DskipServerCopy=true` also passed; tests were skipped and no server was used. The current shaded JAR at 14:57:17 contains the API entrypoint, four GUI resources, Folia scheduler wrapper, and VInject registry metadata. Static scans still show no direct Bukkit scheduler APIs, legacy command interfaces, direct sender messages, or handwritten resource-copy calls. No source changes were needed in this pass.

