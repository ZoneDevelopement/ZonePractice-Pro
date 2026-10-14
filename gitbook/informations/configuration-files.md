---
description: Overview of generated files and what each one controls.
---

# Configuration Files

## Auto-generated files

On startup, ZonePractice maintains these files in `plugins/ZonePracticePro/`:

- `config.yml`
- `language.yml`
- `guis.yml`
- `inventories.yml`
- `sidebar.yml`
- `groups.yml`
- `divisions.yml`
- `playerkit.yml`
- `cosmetic-presets.yml` (created once, never auto-updated)
- `backend.yml`
- `ladders/*.yml`
- `match-history/` (per-player match history files)

## File details

- `config.yml`: Core behavior, queue/event/match settings, integrations, database, knockback, sounds, leaderboard format, cooldowns, fireball/tntsumo/boxing physics — versioned auto-updates, preserves unknown keys
- `language.yml`: All messages in MiniMessage format. GUI titles, item names, lores, chat and action bar messages are all configurable.
- `guis.yml`: GUI definitions with slot layout, icon materials, names, and lores for all plugin GUIs.
- `inventories.yml`: Lobby, FFA, queue, spectator, and staff inventory items with slot positions.
- `sidebar.yml`: Sidebar templates per state — lobby, queue, match, spectate, FFA, staff.
- `groups.yml`: Group metadata (prefix, suffix, name color, sort priority) and per-group match limits.
- `divisions.yml`: Division progression — thresholds, names, colors, and ranked queue requirements.
- `playerkit.yml`: Custom player kit slot limits, shared kit settings.
- `cosmetic-presets.yml`: Armor trim and shield presets for `/cosmetics`. Written once on first start and never updated by the plugin, so edits are kept.
- `backend.yml`: Runtime backend state — do not edit manually.
- `ladders/*.yml`: Individual ladder definitions — type, icon, inventory, effects, settings, match types. Defaults: `archer`, `axe`, `battlerush`, `bedwars`, `boxing`, `bridges`, `builduhc`, `cart`, `crystal`, `diamondpotion`, `fireball`, `gapple`, `mace`, `mlgrush`, `netheritepotion`, `pearlfight`, `sg`, `skywars`, `soup`, `spearelytra`, `spearmace`, `spleef`, `sumo`, `sword`, `tntsumo`.
- `match-history/<uuid>.yml`: Per-player recent match records (also stored in MySQL if enabled).

## Item configuration format

Most configurable GUI/inventory items follow sections like:

- `MATERIAL`
- `NAME`
- `LORE`
- `AMOUNT`
- `ENCHANTMENTS`
- `ITEMFLAGS`

If you want an item hidden from a GUI, keep it in the file and disable/move it using its slot logic instead of deleting unknown keys.

## Update behavior

ZonePractice uses versioned config updates (config version key). Unknown custom keys in `config.yml` are preserved during auto-updates. Always back up `plugins/ZonePracticePro/` before major version upgrades.

## Sidebar configuration

### `SIDEBAR-NAME-FORMAT`

Controls how player names are rendered in all sidebar placeholders. Set this in `sidebar.yml`:

```yaml
# Options:
#   NAME_ONLY            - Just the player name (no prefix, no suffix)
#   PREFIX_NAME          - Prefix + Name (no suffix)
#   NAME_SUFFIX          - Name + Suffix (no prefix)
#   PREFIX_NAME_SUFFIX   - Full format: Prefix + Name + Suffix (default)
SIDEBAR-NAME-FORMAT: PREFIX_NAME_SUFFIX
```

This setting applies globally to all sidebar name placeholders. It does **not** affect chat, tab, or nametag formatting, which are controlled by the player's `/settings` prefix visibility option.

### Placeholders

These placeholders are available in `sidebar.yml`:

| Placeholder | Description | Respects `SIDEBAR-NAME-FORMAT` |
| --- | --- | :-: |
| `%player%` | Your name | ✅ |
| `%playerNameOnly%` | Your name (always prefix/suffix-free) | ❌ |
| `%enemyName%` | Enemy name | ✅ |
| `%enemyNameOnly%` | Enemy name (always prefix/suffix-free) | ❌ |
| `%your_player_head%` / `%enemy_player_head%` | Your / enemy player head (duel sidebar only) | ❌ |
| `%partyLeader%` | Party leader name | ✅ |
| `%partyLeaderNameOnly%` | Party leader name (always prefix/suffix-free) | ❌ |
| `%player1%` | Player 1 name | ✅ |
| `%player1NameOnly%` | Player 1 name (always prefix/suffix-free) | ❌ |
| `%player2%` | Player 2 name | ✅ |
| `%player2NameOnly%` | Player 2 name (always prefix/suffix-free) | ❌ |
| `%player1boxing%` / `%player2boxing%` / `%player3boxing%` | Boxing top player names | ✅ |
| `%topPlayer%` | Event highest-point player (OITC) | ✅ |
| `%enemy%` | Event opponent (Brackets/Sumo) | ✅ |
| `%playerTeamName%` / `%playerTeamColor%` | Your team display name / color | ❌ |
| `%enemyTeamName%` / `%enemyTeamColor%` | Enemy team display name / color | ❌ |
| `%team%` / `%teamColor%` | Your team name / color | ❌ |
| `%rounds%` / `%roundsNumber%` | Your round progress / won count | ❌ |
| `%enemyRounds%` / `%enemyRoundsNumber%` | Enemy round progress / won count | ❌ |
| `%enemyPing%` | Enemy ping | ❌ |
| `%onlinePlayers%` | Total online players | ❌ |
| `%inFightPlayers%` | Players in matches | ❌ |
| `%inQueuePlayer%` | Players in queue | ❌ |
| `%division%` / `%division_short%` | Your division (full / short) | ❌ |
| `%maxMember%` / `%members%` | Party max members / current members | ❌ |
| `%arena%` | Arena display name | ❌ |
| `%ladder%` | Ladder display name | ❌ |
| `%duration%` / `%roundDuration%` / `%matchDuration%` | Match/round duration | ❌ |
| `%ping%` | Your ping | ❌ |
| `%kills%` / `%deaths%` | Your kills/deaths (FFA) | ❌ |
| `%players%` / `%alivePlayers%` / `%spectators%` | Player counts | ❌ |
| `%hits%` / `%enemyHits%` / `%overAllHits%` | Boxing hit counts | ❌ |

## Lobby cosmetics

Players pick a lobby cosmetic in `/cosmetics` → Lobby Items: None, Elytra (elytra and 64 refilling rockets, usable only while gliding with a 1-second cooldown), Wind Charge (comes with an elytra), Trident or Spear (left- or right-click lunge, once per jump). `PLAYER.LOBBY-COSMETICS.DEFAULT-LOBBY-COSMETIC` (default `NONE`) sets the cosmetic for players who never picked one. The default cosmetic needs no permission; every other option needs `zpp.cosmetics.lobby.<type>` (default: op).

`PLAYER.LOBBY-COSMETICS.SLOTS` sets where `ROCKETS`, `WIND_CHARGE`, `TRIDENT` and `SPEAR` go: `OFF_HAND` or a hotbar slot `0`-`8`. With `PLAYER.LOBBY-COSMETICS.PLAYER-SWAP: true`, players can press F to move their cosmetic item between the off hand and the hotbar; the choice is saved.

## Rematch item

After a duel, both players get a rematch item in their lobby inventory (`LOBBY-BASIC.NORMAL.REMATCH` in `inventories.yml`). Set `OPPONENT-HEAD: true` to show it as the opponent's player head instead of `MATERIAL`. Its `NAME` and `LORE` support `%opponent%` (the opponent's name) and `%opponent_head%` (the opponent's head shown inside the text).

## Duel start message placeholders

`MATCH-START-UNRANKED` and `MATCH-START-RANKED` in `language.yml` also support `%your_player_head%` and `%enemy_player_head%`. Each player sees their own head and their opponent's.

## Player settings custom buttons

Add buttons to the `/settings` GUI under `GUIS.PLAYER-SETTINGS.CUSTOM-ITEMS` in `guis.yml`. Each entry takes `SLOT` (0-based, can replace a built-in button), `NAME`, `MATERIAL`, `LORE`, an optional `PERMISSION`, `EXECUTOR` (`PLAYER` or `CONSOLE`), `COMMAND` (no leading slash, `%player%` is the clicker's name) and `CLOSE-ON-CLICK`. Set the GUI size with `GUIS.PLAYER-SETTINGS.ROWS` (1-6) and move or hide (`-1`) the built-in buttons with `GUIS.PLAYER-SETTINGS.SLOTS`. Custom entries are kept when `guis.yml` auto-updates.

## Cosmetic presets

`cosmetic-presets.yml` defines pre-made designs players pick in `/cosmetics` (Presets button in the armor trim and shield menus). A selected preset overrides the player's own design until they pick "Use My Own Design" or edit their own design.

- `ARMOR-TRIMS.<id>`: `NAME`, `ICON`, `PATTERN` and `MATERIAL` (trim ids such as `eye` and `gold`) for every piece, with optional `HELMET`/`CHESTPLATE`/`LEGGINGS`/`BOOTS` overrides that take their own `PATTERN` and `MATERIAL`.
- `SHIELDS.<id>`: `NAME`, `BASE-COLOR` and `LAYERS` as `COLOR:pattern` (bottom to top, max 6).

Each preset needs `zpp.cosmetics.preset.trim.<id>` or `zpp.cosmetics.preset.shield.<id>`. The file is never overwritten by updates; delete it to get the bundled presets back. Manual changes apply after a restart.

Admins with `zpp.practice.preset` can add presets in-game with `/practice preset add`, which applies immediately. Rename the item in your hand with `/practice rename <name>` first; that name becomes the preset `NAME` and its plain text the preset id. Holding a shield with a base color or patterns (max 6) saves a shield preset. Otherwise the trims of your worn armor are saved (each piece keeps its own trim; pieces without one use the first piece's trim), or, if you wear no trimmed armor, the trim of the held armor piece for all four pieces; the held item becomes the preset icon. An existing id is never overwritten.

## FFA kit switching

Players switch kits in an FFA arena with `/ffa kit`. `FFA.KIT-SWITCH-COOLDOWN` (seconds, default `0` = off) makes them wait that long after a switch before switching again. While combat-tagged, `/ffa kit` is blocked as well when `FFA.COMBAT-LOG.BLOCK-KIT` is `true`.

## Shrinking border

In duel and party matches (Party FFA, Party Split, Party vs Party), each match can get its own world border around its arena. It stays hidden until it starts shrinking (after the start delay), then shrinks from the arena's size to the final size. Only the match's living fighters see it; spectators and eliminated players don't see it, can move freely and never take border damage, so matches sharing a non-build arena each have their own border. Fighters outside it take damage that ignores armor. A border death credits the last player who hit them, like a void kill. The border resets every round.

```yaml
SHRINKING-BORDER:
  ENABLED: true
  WARNING-DISTANCE: 5
  ANNOUNCE-BEFORE: 10
  DEFAULTS:
    START-DELAY: 120
    SHRINK-DURATION: 120
    FINAL-SIZE: 10
    DAMAGE: 1.0
    DAMAGE-INTERVAL: 1
```

- `ENABLED`: master switch. `false` turns the shrinking border off everywhere.
- `WARNING-DISTANCE`: distance in blocks from the border at which the screen turns red.
- `ANNOUNCE-BEFORE`: seconds before the border starts moving that the warning is sent. `0` disables the warning.
- `DEFAULTS.START-DELAY`: seconds to wait before the border starts shrinking.
- `DEFAULTS.SHRINK-DURATION`: seconds the border takes to shrink to the final size.
- `DEFAULTS.FINAL-SIZE`: size of the border in blocks once it has finished shrinking.
- `DEFAULTS.DAMAGE`: damage dealt to players outside the border each interval, ignoring armor (`2.0` is one heart).
- `DEFAULTS.DAMAGE-INTERVAL`: seconds between damage ticks for players outside the border.

`DEFAULTS` only seed ladders that have no border settings yet. Per-ladder values are edited in the ladder Settings GUI and stored under `settings.border` in the ladder file.

Messages are in `language.yml`: `FIGHT.SHRINKING-BORDER.STARTING-SOON` (`%seconds%`), `FIGHT.SHRINKING-BORDER.STARTED`, `FIGHT.DEATH-MESSAGES.BORDER` and `FIGHT.DEATH-MESSAGES.BORDER-BY-PLAYER` (`%killer%`).
