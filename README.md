# UltimateFishing

Modern Vortex/SongodaCore rewrite of UltimateFishing for Paper 1.21.11.

The plugin keeps the legacy uf command surface, fishing rarity and bait behavior,
sell/bait-shop/leaderboard GUIs, tournament flow, Vault-compatible economy handling,
and persistent caught-fish statistics.

Configuration is split into config.yml, rarity.yml, bait.yml, and tournament.yml
through VInject YAML beans. The first database migration preserves the legacy
ultimatefishing_caught table and imports its rows into players.yml once; unknown
rarity identifiers are retained.
