# Feature Overview

## Core gameplay systems

- **17 ladder types**: BASIC, BUILD, SUMO, TNT_SUMO, BOXING, PEARL_FIGHT, SPLEEF, SKYWARS, BEDWARS, FIREBALL_FIGHT, MLG_RUSH, BRIDGES, BATTLE_RUSH, CREEPER, PILLARS, RANDOMIZER, GHAST_PVP (each team stands on, and can ride, its own happy ghast over the void; kill the ghast or the players). The 26 bundled ladder files are named configurations built from these types, not 26 additional types.
- Ladders with ranked/unranked support and per-ladder settings (hearts, cooldowns, effects, match types)
- Bedwars and Fireball Fight: the team whose bed is destroyed gets a "BED DESTROYED" title
- Sneak to skip the match and round start countdown: when every fighter sneaks, the countdown ends early (`MATCH-SETTINGS.SNEAK-TO-SKIP-COUNTDOWN`)
- Eliminated players show a strikethrough name in the tab list during a running match (`MATCH-SETTINGS.STRIKE-DEAD-PLAYERS-IN-TAB`)
- Per-ladder build options: destroyable blocks, break-all-blocks and TNT auto-ignite; `ARENA.PROTECTED-BLOCKS` keeps listed arena block materials unbreakable even with break-all-blocks
- Arenas with build/non-build logic and async arena copy handling (FAWE supported)
- Arenas and event maps can be built in any world, except the lobby world and arena copy worlds
- Arena rollback for matches, events and FFA build arenas, plus a fast copy mode
- Arena gates: map-built cages around the spawns that open with an animation (sink, rise, shrink, doors, shatter, wave, instant or random) when the round starts; in shared non-build arenas every match sees only its own gates
- Per-arena time of day and weather for matches and FFA arenas, and an optional locator bar that only shows the players of the same match
- Optional shrinking border in duel and party matches, configurable per ladder (start delay, shrink time, final size, damage); each match gets its own border, even in shared non-build arenas; arenas can also have a static, non-shrinking border players cannot pass
- Rematch item after duels, optionally shown as the opponent's player head
- Filtered random arena selection in `/duel`: right-click multiple arenas in the arena selector to build a subset, then left-click Random Arena to pick randomly from the selected arenas (right-click Random Arena to clear)
- Per-duel and party match settings (`zpp.duel.settings`, `zpp.party.settings`): override ladder, arena, and match defaults (time, weather, locator bar, health indicator, regen, hunger, saturation, hearts, fall damage, damage increase, attack cooldown, damage ticks, wind charge reset, empty bottle removal, siphon, gamemode, crafting, item/death drops, build rules, countdown, glow time, shrinking border) with automatic ladder-type filtering and admin-configurable custom command buttons in `guis.yml`
- Bot practice: fight PvP bots from a bot addon (such as ZPP-Bots) on Basic and Build ladders, with rounds, per-round player and bot inventory links, results, rematch, sidebar and spectators; training only, no Elo or match history (see [Bot Practice](../setup-guides/bot-practice.md))
- **7 event modes**: LMS, OITC, TNTTag, Brackets, Sumo, Splegg, Juggernaut
- **3 party modes**: Party FFA, Party Split, Party vs Party
- FFA arenas with join/leave/kit/spectate flows
- FFA combat tag that blocks leaving and kit switching, with a kit switch cooldown
- In-fight command filter (whitelist or blacklist) for matches, FFA and events
- Spectator system with spectator mode, spectator menu and random match spectating
- Spectator Messages player setting: fighters can choose to see the chat of their spectators (off by default)
- Follow mode (`/follow <player>`): spectate a player's matches automatically and stay out of the queue; blocked when the player has Allow Spectators turned off
- Auto-scheduled events via `AUTO-EVENTS` config

## Queue systems

- Combined ranked/unranked queue GUI with switcher
- Ranked and unranked queues can each be switched off (`QUEUE.RANKED.ENABLED`, `QUEUE.UNRANKED.ENABLED`); a restart is needed for the lobby hotbar items
- Multi-queue: queue for multiple ladders simultaneously (`zpp.queue.multi`)
- Division-based queue search narrowing
- Custom kit queue (`/customqueue`) — host or join custom-kit matchmaking
- Category-based ladder selection (PVP / MINIGAMES)
- Dynamic ELO range expansion over time for ranked matching
- Ranked Elo modes (SKILL or RANDOM), an Elo change cap, and a minimum division for ranked queues
- Auto-queue: re-queue the same ladder after a duel (per-player setting)

## Player progression and data

- Division/rank progression (`divisions.yml`) with ranked requirements
- Optional promotion and defense series for ranked duels (`divisions.yml` `SERIES`, off by default)
- Groups (`groups.yml`) with per-group daily ranked/unranked limits, event and party limits, kit counts, and chat, nametag and sidebar formats
- Ranked bans (`/practice ranked ban`) and daily limits per group
- Match history (`/matchhistory`) — last 5 matches per player
- Rivalry record: each 1v1 duel starts with your lifetime match wins and losses against that opponent (`MATCH.DUEL.RIVALRY` in `language.yml`). Toggle it with `MATCH-SETTINGS.RIVALRY-MESSAGE` in `config.yml`.
- Per-ladder and global statistics (wins, losses, elo, streaks, kills)
- Optional MySQL/MariaDB support with HikariCP connection pooling
- Leaderboard holograms (global, ladder static, ladder dynamic)
- 8 leaderboard types: ELO, Wins, Kills, Deaths, Win Streak, Best Win Streak, Lose Streak, Best Lose Streak

## Player customization

- Cosmetics GUI (`/cosmetics`): armor trims (5 tiers + all patterns/materials, plus admin presets), death effects (11+ effects), shield banner layouts (up to 6 layers, plus admin presets), lobby cosmetics (elytra with refilling rockets, wind charge, trident and spear with left-click boost), placed in the off hand or hotbar per config
- Custom player kits via `/editor` — full inventory editor with armor, weapons, tools, bows, potions, shulker boxes and an Ender Chest button for the kit's ender chest contents, plus optional category tabs in the ladder list; `/editor` menu rows, icon slots (`PREMADE-LADDER.SLOT`, `PLAYER-LADDER.SLOT`), and own-kit visibility (`PLAYER-LADDER.ENABLED`) are configurable in `guis.yml`
- Potion effects for custom kits: the Effects icon in the `/editor` kit menu uses the same controls as the ladder effect editor
- Kit sharing via codes (`/copykit <code>`)
- Name formatting (`/nick`) with MiniMessage display name support
- Player settings GUI (`/settings`) — toggle duel requests, scoreboard, private messages, party invites, player hider, spectate, world time, prefix visibility, fly
- Golden heads with a custom texture, cooldown and potion effects

## Admin and moderation

- Setup manager GUI (`/setup`)
- Staff mode (`/staff`) with vanish, fly, staff chat, force end, stop
- Extended `/practice` admin subcommands: `lobby`, `arenas`, `teleport`, `info`, `rename`, `elo`, `ranked`, `unranked`, `exp`, `reset`, `nametag`, `reload`, `hologram`
- Queue ignore toggle (`/ignorequeue <player>`)
- OP bypass controls per-feature in config
- Lobby protection with per-action toggles (`PLAYER.LOBBY-PROTECTION`)
- Packet-based nametags with TAB integration
- Developer API for addons (see [For Developers](../extra/for-developers.md))
- Auto-save with configurable interval
- bStats and FastStats analytics
