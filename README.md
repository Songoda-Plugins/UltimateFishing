# UltimateFishing

Modern Vortex/SongodaCore rewrite of UltimateFishing for Paper, Purpur, and Folia.

The minimum Minecraft server version for this rewrite is 1.18.2 on Paper and Purpur.
It compiles against the Paper 1.18.2 API and requires Java 17 at minimum; newer
Minecraft releases may require a newer Java runtime. Folia support is declared for
Folia releases and uses SongodaCore's scheduler compatibility layer.

The plugin keeps the legacy uf command surface, fishing rarity and bait behavior,
sell/bait-shop/leaderboard GUIs, tournament flow, Vault-compatible economy handling,
and persistent caught-fish statistics.

Configuration is split into config.yml, rarity.yml, bait.yml, and tournament.yml
through VInject YAML beans. The first database migration preserves the legacy
ultimatefishing_caught table and imports its rows into players.yml once; unknown
rarity identifiers are retained.
