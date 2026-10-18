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

- `config.yml`: Core behavior, queue/event/match settings, integrations, database, knockback, sounds, leaderboard format, cooldowns, fireball/tntsumo/boxing physics — versioned auto-updates
- `language.yml`: All messages in MiniMessage format. GUI titles, item names, lores, chat and action bar messages are all configurable.
- `guis.yml`: GUI definitions with slot layout, icon materials, names, and lores for all plugin GUIs.
- `inventories.yml`: Lobby, FFA, queue, spectator, and staff inventory items with slot positions.
- `sidebar.yml`: Sidebar templates per state — lobby, queue, match, spectate, FFA, staff.
- `groups.yml`: Group names, rank order (`WEIGHT`), prefix, suffix and lobby nametag, chat format, daily and event/party limits, party size and custom kit counts. Loaded at startup.
- `divisions.yml`: Division progression — thresholds, names, colors, and ranked queue requirements.
- `playerkit.yml`: Custom player kit slot limits, shared kit settings.
- `cosmetic-presets.yml`: Armor trim and shield presets for `/cosmetics`. Written once on first start and never updated by the plugin, so edits are kept.
- `backend.yml`: Runtime backend state — do not edit manually.
- `ladders/*.yml`: Individual ladder definitions — type, icon, inventory, effects, settings, match types. Defaults: `archer`, `axe`, `battlerush`, `bedwars`, `boxing`, `bridges`, `builduhc`, `cart`, `creeper`, `crystal`, `diamondpotion`, `fireball`, `gapple`, `mace`, `mlgrush`, `netheritepotion`, `pearlfight`, `sg`, `skywars`, `soup`, `spearelytra`, `spearmace`, `spleef`, `sumo`, `sword`, `tntsumo`.
- `match-history/<uuid>.yml`: Per-player recent match records (also stored in MySQL if enabled).

### Textured player heads in MiniMessage text

Besides the standard tags, MiniMessage text (`language.yml`, sidebars, group formats and so on) supports textured player heads. This needs Minecraft 1.21.9 or newer on the client.

| Tag | Description |
|---|---|
| `<head_texture:VALUE>` (alias `<headtexture:VALUE>`) | Renders a head from a texture. Add `:false` as a second argument to hide the hat layer (shown by default). |
| `<head:VALUE>` | Renders a textured head when VALUE is a texture. Anything else (player name, UUID) is handled by the standard `<head>` tag. |

`VALUE` can be a full `https://` texture URL, a 64 character texture hash (short for `https://textures.minecraft.net/texture/<hash>`), or an already Base64 encoded textures value. Quote the value if it contains a colon, for example a URL.

```yaml
SOME-MESSAGE: "<head_texture:\"https://textures.minecraft.net/texture/HASH\"> <white>Welcome!"
SOME-OTHER-MESSAGE: "<head:HASH:false> <white>No hat layer"
```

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

When a new plugin version changes a bundled file, the file updates itself on the next start (each file has a `VERSION` key; do not edit it):

- Your edited values are kept. New options are added with their defaults.
- Options that were removed from the plugin are deleted from your file. Renamed options keep your value.
- Before a file is updated, the old copy is saved to `plugins/ZonePracticePro/backups/<file>-v<old version>.yml`. The console lists how many options were added and which ones were removed.
- These sections belong to you and are never changed by an update. Entries you add stay, and default entries you delete stay deleted:
  - `groups.yml`: `GROUPS`
  - `divisions.yml`: `DIVISIONS`
  - `sidebar.yml`: `GROUP-EXTENSIONS`
  - `config.yml`: `QUEUE.UNRANKED.SELECTOR-GUI.CATEGORIES`, `QUEUE.UNRANKED.SELECTOR-GUI.CATEGORY-SELECTOR-SLOTS` and the same two under `QUEUE.RANKED.SELECTOR-GUI`
  - `guis.yml`: `GUIS.PLAYER-SETTINGS.CUSTOM-ITEMS`, `GUIS.COSMETICS.HUB.ADDON-SLOTS`, `GUIS.FFA.LADDER-SELECTOR.LADDER-SLOTS`, `GUIS.KIT-EDITOR.LADDER-SELECTOR.CATEGORIES`
  - `inventories.yml`: every `EXTRA` section
  - `playerkit.yml`: `GUI.MAIN-ARMOR.ICONS.HELMETS`, `CHESTPLATES`, `LEGGINGS`, `BOOTS` and `DISABLED-ENCHANTS`
- Custom keys you add anywhere else are removed on the next update. Keep your own additions inside the sections above.

## Cosmetics menu text

All text in the cosmetics menus (hub, lobby items, death effects, armor trims, shields) is in `guis.yml` under `GUIS.COSMETICS`. Set a single lore line to `""` to hide it.

## Reloading

`/practice reload` reloads `config.yml`, `language.yml`, `guis.yml`, `inventories.yml`, `divisions.yml`, `backend.yml`, `sidebar.yml`, the Golden Head and the nametags. It does not reload `groups.yml`, `playerkit.yml`, `cosmetic-presets.yml`, ladders or the MySQL connection. Restart the server after changing those.

These keys are read only at startup, so restart after changing them: `ARENA.FAST-COPY.ENABLED`, `ARENA.FAST-COPY.USE-FAWE`, `ARENA.FAST-COPY.MULTIPLIER`, `MATCH-SETTINGS.ROLLBACK.MULTIPLIER`, `PLAYER.JOIN-TELEPORT-LOBBY`, `PLAYER.NAMETAG-MANAGEMENT.ENABLED`, `MATCH-SETTINGS.PARTY.SPLIT-TEAM-DAMAGE` and `MATCH-SETTINGS.PARTY.PARTY-VS-PARTY-TEAM-DAMAGE`. All `KNOCKBACK.*` values, the `MYSQL-DATABASE`, `AUTO-SAVE` and `PLAYER.DELETE-INACTIVE-USER` settings also need a restart.

## MySQL

Set `MYSQL-DATABASE.ENABLED: true` and fill in `MYSQL-DATABASE.CONNECTION` (`HOST`, `PORT`, `DATABASE`, `USER`, `PASSWORD`). The tables are created automatically when the plugin connects.

Only player stats and match history are stored in MySQL. Everything else stays in the player's `profiles/<uuid>.yml` file. Stats are saved every `SAVE-PERIOD` minutes (default `5`) and on shutdown. Disabling a ladder deletes that ladder's stats rows for all players.

## Inactive profiles

With `PLAYER.DELETE-INACTIVE-USER.ENABLED: true` (default), the plugin checks once a day for players who have not joined for more than `PLAYER.DELETE-INACTIVE-USER.DAYS` days (default `30`). Their profile file and MySQL stats are deleted.

## Auto save

`AUTO-SAVE.ENABLED` (default `true`) saves events, arenas, ladders, profiles, holograms and backend data every `AUTO-SAVE.INTERVAL` minutes (default `10`). `AUTO-SAVE.ALERT` sends a message to players with `zpp.autosave.alert` when a save runs.

Keep it on. With auto save off, the periodic save never runs. Progress is then written only on shutdown and when a player quits, so a crash can lose everything changed since then.

## Groups

A player gets the group with the highest `WEIGHT` for which they have the permission `zpp.group.<name>` (name in lowercase). Players with no group permission get the lowest-weight group (`DEFAULT`). Ops always get the highest-weight group (`ADMIN` by default). Groups are loaded at startup, so restart after editing `groups.yml`.

Each group sets:

- `UNRANKED-PER-DAY` and `RANKED-PER-DAY`: daily unranked and ranked match limits. They reset every day at 23:59:59 server time while `ADMIN-SETTINGS.DAILY-LIMIT-RESET` is `true` (default).
- `EVENT-START-PER-DAY` and `PARTY-BROADCAST-PER-DAY`: events the player can start and party broadcasts the player can send per day.
- `PARTY-MEMBER-LIMIT`: maximum party size.
- `CUSTOM-KIT` and `MODIFIABLE-KIT-PER-LADDER`: custom kit counts. `CUSTOM-KIT: 0` disables `/editor`. Values above 5 (`CUSTOM-KIT`) or 4 (`MODIFIABLE-KIT-PER-LADDER`) are set to 0.
- `CHAT-FORMAT`: chat format, used when `PLAYER.GROUP-CHAT.ENABLED` is `true`.
- `LOBBY-NAMETAG`: `PREFIX`, `NAME`, `SUFFIX` and `SORT-PRIORITY` for lobby nametags.

The group line in the sidebar is set under `GROUP-EXTENSIONS` in `sidebar.yml`.

The default group has `EVENT-START-PER-DAY: 0` and `PARTY-BROADCAST-PER-DAY: 0`, so its players cannot start events or send party broadcasts until you raise these values.

## Queues and ranked

- **Queue selector:** the queue GUIs only show ladders listed under `QUEUE.UNRANKED.SELECTOR-GUI.CATEGORIES.<category>.LADDERS` and `QUEUE.RANKED.SELECTOR-GUI.CATEGORIES.<category>.LADDERS`. Add a new ladder to these lists (uppercase, e.g. `CREEPER`) to show it. Add it to both to offer it ranked and unranked.
- **Elo system:** `QUEUE.RANKED.ELO-SYSTEM.MODE` is `SKILL` (default), which uses the Elo formula with `K-FACTOR` (default `32`) as the most points at stake in one match. Beating a higher-rated player gives more points. `RANDOM` gives both players the same random change from `QUEUE.RANKED.ELO-CHANGE` (default `5-12`).
- **Elo cap:** `QUEUE.RANKED.ELO-SYSTEM.MAX-CHANGE` (default `25`) is the most Elo a player can gain or lose in one ranked match. `0` disables the cap.
- **Elo range:** while a player waits for a ranked match, the allowed Elo difference grows by `QUEUE.RANKED.ELO-RANGE-INCREASE` (default `20`) every `QUEUE.RANKED.ELO-RANGE-TIME` seconds (default `5`).
- **Ranked max ping:** `QUEUE.RANKED.MAX-PING` (default `300`). Players above this ping cannot join the ranked queue.
- **Combined queue:** `QUEUE.COMBINED.ENABLED` (default `false`) shows one queue item instead of separate ranked and unranked items. `DEFAULT-GUI` (`UNRANKED`) picks the GUI that opens first, and `SWITCH-ENABLED` (default `false`) turns on the switcher.
- **Multi-queue:** `QUEUE.MULTI.ENABLED` (default `true`) lets players with `QUEUE.MULTI.PERMISSION` (default `zpp.queue.multi`) queue for several ladders at once. `MAX-LADDERS` (default `3`) sets the limit. `-1` or `0` means unlimited.

## Divisions

`DIVISIONS.MIN-DIVISION-FOR-RANKED` (default `SILVER2`) is the lowest division that can join ranked queues. Use the config name from `divisions.yml`, not the full name. Players below it get the ranked requirement message. Players with `zpp.bypass.ranked.requirements` skip this check.

In `divisions.yml`, `REQUIRE.WINS` and `REQUIRE.ELO` (both default `true`) choose which requirements a division checks: the player must meet `REQUIREMENTS.WINS` and/or `REQUIREMENTS.ELO`. If both are `false`, wins are used.

## Admin bypass

The `ADMIN-SETTINGS.OP-BYPASS-*` keys protect ops from changes made by other staff with commands. All default to `true`:

- `OP-BYPASS-ELO-CHANGE`: `/practice elo` cannot change an op's elo.
- `OP-BYPASS-UNRANKED-CHANGE` and `OP-BYPASS-RANKED-CHANGE`: `/practice unranked` and `/practice ranked` cannot change an op's daily limits.
- `OP-BYPASS-EXP-CHANGE`: `/practice exp` cannot change an op's experience.
- `OP-BYPASS-INFOGUI`: an op's info GUI can only be opened by the op.
- `OP-BYPASS-FULL-RESET`: `/practice reset` on an op only works on the op themselves.

`ADMIN-SETTINGS.DAILY-LIMIT-RESET` (default `true`) resets every player's daily ranked, unranked, event start and party broadcast limits at 23:59:59 server time. Set it to `false` to keep limits until they are reset with commands.

The command stops with a message saying the target is an op. Ops can still change their own values. To test these commands on an op, set the key to `false` or use a non-op account.

## Chat

- `CHAT.SERVER-CHAT-ENABLED` (default `true`): ZonePractice formats chat. If another chat plugin formats chat, turn this off to avoid conflicts.
- `PLAYER.GROUP-CHAT.ENABLED` (default `true`): chat uses the sender's group `CHAT-FORMAT`. It needs `CHAT.SERVER-CHAT-ENABLED`.
- `CHAT.ISOLATE-MATCH-CHAT` (default `true`): players in a match or FFA only see chat from fighters in their own fight.

## Nametags

`PLAYER.NAMETAG-MANAGEMENT.ENABLED` (default `true`): ZonePractice manages nametags (prefix, suffix and color) and the tab list. When TAB is installed, its nametags are hidden. Set it to `false` to leave nametags and the tab list to other plugins. This needs a restart.

## Lobby protection

`PLAYER.LOBBY-PROTECTION` controls what players can do in the lobby. Each key is `false` by default, which blocks that action: `allow-damage`, `allow-hunger`, `allow-velocity`, `allow-block-break`, `allow-block-place`, `allow-inventory-interact`, `allow-item-drop`, `allow-item-pickup` and `allow-lobby-interact`. Set a key to `true` to allow the action.

`allow-velocity: true` keeps knockback from hits while `allow-damage` is `false`. Block break and place, inventory, lobby interact and item pickup are also skipped for players with `zpp.admin`.

## Auto-queue

After a duel, auto-queue puts the player back in the same ladder and weight class. It needs all of these:

- `MATCH-SETTINGS.AUTO-QUEUE.ENABLED` (default `true`): server-wide switch.
- `PLAYER.DEFAULT-SETTINGS.AUTOQUEUE` (default `false`): starting value for players.
- `zpp.settings.autoqueue`: lets the player change the setting in `/settings`.

## Match commands

- `MATCH-SETTINGS.START-COMMAND.<LADDER>` runs console commands for that ladder. Write the ladder name in uppercase (e.g. `GAPPLE`). The `MATCH` list runs when a match starts and the `ROUND` list runs at the start of each round. `%player%` is replaced with each fighter's name.
- `MATCH-SETTINGS.END-COMMAND.DUEL.UNRANKED` and `MATCH-SETTINGS.END-COMMAND.DUEL.RANKED` have `WINNER-COMMANDS` and `LOSER-COMMANDS` lists, run from console when a duel ends. In `WINNER-COMMANDS`, `%player%` is the winner. In `LOSER-COMMANDS`, `%player%` is the loser. `%opponent%` is the other player.

## Command filter

`COMMAND-FILTER` limits which commands players can use while in a match, FFA or event. It is off by default (`ENABLED: false`).

- `MODE: WHITELIST` allows only ZonePractice commands and the commands in `COMMANDS`.
- `MODE: BLACKLIST` blocks only the commands in `COMMANDS`.
- List command names without `/`. Aliases must be listed separately. Namespaced commands (`plugin:command`) are matched by the part after the colon.
- Players with `zpp.bypass.commands` are not filtered. Spectators are not filtered.

## Event defaults

`EVENT.AUTO-EVENTS` (default `true`) turns scheduled events on or off. Each event type has an `AUTO-EVENTS` list of start times in 24-hour `HH:mm` format. By default an LMS event starts at `18:30` every day (`EVENT.LMS.AUTO-EVENTS`).

Each default event winner command gives 3 extra ranked matches (`practice ranked add %player% 3`). OITC also runs `eco give %player% 10`, which needs an economy plugin that provides the `eco` command. See the [event setup guide](../setup-guides/event-setup.md).

## Spectator menu

`SPECTATOR-SETTINGS` in config.yml controls what the spectator menu lists:

- `SPECTATOR-MENU`: turns the spectator menu on or off.
- `SPECTATOR-MENU-FFA` (default `true`): when `false`, FFA arenas are not listed and the random spectate item never picks one. Lines that contain `%spectators%` are also removed from the FFA game sidebars (`FFA.GAME` in sidebar.yml).
- `SPECTATOR-MENU-EVENTS` (default `true`): when `false`, events are not listed.

With both off, the menu lists only matches.

`SPECTATOR-SETTINGS.MATCH-GAMEMODE` (default `SURVIVAL`) sets the game mode of match spectators. With `SPECTATOR`, they use Minecraft's spectator mode and can fly through blocks. Their hotbar items can't be used directly there, so double-tapping sneak opens them as a menu. Spectator mode's own teleport menu only teleports inside the watched arena.

The Fighters menu lists only fighters who are still alive. Players eliminated from a party match that keeps going get the Fighters item in their hotbar (`SPECTATOR.MATCH.ELIMINATED-TARGETS` in inventories.yml, slot `4`, on by default).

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

### Centering lines

Add `<center>` to the start of a line to center it on the sidebar:

```yaml
LOBBY:
  NORMAL:
    - "<center><gold>%player%"
```

The padding is calculated after placeholders are replaced, so lines with variable-length values such as player names stay centered. Lines are centered relative to the widest line on the board. It also works in `guis.yml`: in a GUI title, `<center>` centers the title across the chest; in an item's `NAME` and `LORE`, it centers that line on the widest line of the item's tooltip.

```yaml
NAME: "<center><gold>Unranked Queue"
LORE:
  - "<center><gray>Click to join"
```

### Placeholders

These placeholders are available in `sidebar.yml`:

| Placeholder | Description | Respects `SIDEBAR-NAME-FORMAT` |
| --- | --- | :-: |
| `%player%` | Your name | ✅ |
| `%playerNameOnly%` | Your name (always prefix/suffix-free) | ❌ |
| `%enemyName%` | Enemy name | ✅ |
| `%enemyNameOnly%` | Enemy name (always prefix/suffix-free) | ❌ |
| `%your_player_head%` / `%enemy_player_head%` | Your / enemy player head (duel sidebar only) | ❌ |
| `%partyLeader%` | Party leader name (lobby party sidebar; your party in party vs party) | ✅ |
| `%partyLeaderNameOnly%` | Party leader name (always prefix/suffix-free; lobby party sidebar and party vs party) | ❌ |
| `%enemyPartyLeader%` | Enemy party leader name (party vs party) | ✅ |
| `%enemyPartyLeaderNameOnly%` | Enemy party leader name (always prefix/suffix-free, party vs party) | ❌ |
| `%team1Leader%` / `%team2Leader%` | Party leader of team 1 / team 2 (party vs party spectator sidebar) | ✅ |
| `%team1LeaderNameOnly%` / `%team2LeaderNameOnly%` | Same, always prefix/suffix-free | ❌ |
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
| `%ladder%` | Ladder display name (FFA spectator sidebar: the arena's ladders, comma-separated) | ❌ |
| `%duration%` / `%roundDuration%` / `%matchDuration%` | Match/round duration | ❌ |
| `%ping%` | Your ping | ❌ |
| `%kills%` / `%deaths%` | Your kills/deaths (FFA) | ❌ |
| `%players%` / `%alivePlayers%` / `%spectators%` | Player counts | ❌ |
| `%hits%` / `%enemyHits%` / `%overAllHits%` | Boxing hit counts | ❌ |

## Lobby cosmetics

Players pick a lobby cosmetic in `/cosmetics` → Lobby Items: None, Elytra (elytra and 64 refilling rockets, usable only while gliding with a 1-second cooldown), Wind Charge (comes with an elytra), Trident or Spear (left- or right-click lunge, once per jump; see `LEFT-CLICK-TRIGGER`). `PLAYER.LOBBY-COSMETICS.DEFAULT-LOBBY-COSMETIC` (default `NONE`) sets the cosmetic for players who never picked one. The default cosmetic needs no permission; every other option needs `zpp.cosmetics.lobby.<type>` (default: op).

`PLAYER.LOBBY-COSMETICS.SLOTS` sets where `ROCKETS`, `WIND_CHARGE`, `TRIDENT` and `SPEAR` go: `OFF_HAND` or a hotbar slot `0`-`8`. With `PLAYER.LOBBY-COSMETICS.PLAYER-SWAP: true`, players can press F to move their cosmetic item between the off hand and the hotbar; the choice is saved. With `PLAYER.LOBBY-COSMETICS.LEFT-CLICK-TRIGGER: false` (default `true`), Trident and Spear lunge on right-click only, so players who left-click an NPC are not launched.

## Rematch item

After a duel, both players get a rematch item in their lobby inventory (`LOBBY-BASIC.NORMAL.REMATCH` in `inventories.yml`). Set `OPPONENT-HEAD: true` to show it as the opponent's player head instead of `MATERIAL`. Its `NAME` and `LORE` support `%opponent%` (the opponent's name) and `%opponent_head%` (the opponent's head shown inside the text).

## Duel start message placeholders

`MATCH-START-UNRANKED` and `MATCH-START-RANKED` in `language.yml` also support `%your_player_head%` and `%enemy_player_head%`. Each player sees their own head and their opponent's.

## Player settings custom buttons

Add buttons to the `/settings` GUI under `GUIS.PLAYER-SETTINGS.CUSTOM-ITEMS` in `guis.yml`. Each entry takes `SLOT` (0-based, can replace a built-in button), `NAME`, `MATERIAL`, `LORE`, an optional `PERMISSION`, `EXECUTOR` (`PLAYER` or `CONSOLE`), `COMMAND` (no leading slash, `%player%` is the clicker's name) and `CLOSE-ON-CLICK`. Set the GUI size with `GUIS.PLAYER-SETTINGS.ROWS` (1-6) and move or hide (`-1`) the built-in buttons with `GUIS.PLAYER-SETTINGS.SLOTS`. Custom entries are kept when `guis.yml` auto-updates.

Addon cosmetic categories appear in the `/cosmetics` hub below the built-in buttons. To put one in a fixed slot, add `<category id>: <slot>` under `GUIS.COSMETICS.HUB.ADDON-SLOTS` in `guis.yml` (for example `zppbadges: 22`). Slots are 0-based; 10, 12, 14 and 16 are taken by the built-in buttons. The hub grows to fit the highest slot, up to 6 rows. Categories without an entry fill the remaining slots, and the entries are kept when `guis.yml` auto-updates.

The FFA ladder selector, which opens when an FFA arena has more than one ladder, has its size in `GUIS.FFA.LADDER-SELECTOR.ROWS` (1-6) in `guis.yml`. To put a ladder in a fixed slot, add `<ladder name>: <slot>` under `GUIS.FFA.LADDER-SELECTOR.LADDER-SLOTS` (for example `NoDebuff: 11`). Slots are 0-based. Ladders without an entry fill the first free slots, and the entries are kept when `guis.yml` auto-updates. A change to `ROWS` needs a server restart.

## Pillars of Fortune

`PILLARS.EVERYTHING` in config.yml sets the item pool of Pillars ladders with Everything Mode on. `BLOCK-AMOUNT` (default `1`) is the stack size for blocks. `BLACKLIST` lists items that are never given: material names, with `*` as a wildcard (for example `*_SPAWN_EGG`). Item interval and items per drop are set per ladder in the ladder Settings GUI.

## Randomizer

Randomizer ladders have no config.yml keys. Their pool is stored in the ladder file as `randomizer-pool` (ladder name → weight, edited in the Randomizer Kit Pool GUI). `settings.randomizer.shared-kit` holds the Same Kit For Everyone toggle.

Messages are in `language.yml`: `MATCH.RANDOMIZER-KIT` (`%kit%`, the kit name sent to each player at the start of a round), `LADDER.STATUS-CHANGE.RANDOMIZER.NO-POOL` and `LADDER.LADDER-TYPES.RANDOMIZER`.

## Arena gates

`ARENA.GATES` in config.yml controls the gate animations. Gates themselves are marked per arena with the setup wand (see [Arena setup](../setup-guides/arena-setup.md#gates)).

- `DEFAULT-ANIMATION` (default `SINK`): animation for arenas without their own. `INSTANT`, `SINK`, `RISE`, `SHRINK`, `DOORS`, `SHATTER`, `WAVE` or `RANDOM`.
- `DURATION` (default `20`): animation length in ticks (20 ticks = 1 second), 5-100.
- `PARTICLES` (default `true`): block particles for `INSTANT`, `SHATTER` and `WAVE`.
- `MAX-BLOCKS` (default `256`): maximum blocks in one gate.

The opening sound is `SOUNDS.ARENA_GATE_OPEN`.

## Cosmetic presets

`cosmetic-presets.yml` defines pre-made designs players pick in `/cosmetics` (Presets button in the armor trim and shield menus). A selected preset overrides the player's own design until they pick "Use My Own Design" or edit their own design.

- `ARMOR-TRIMS.<id>`: `NAME`, `ICON`, `PATTERN` and `MATERIAL` (trim ids such as `eye` and `gold`) for every piece, with optional `HELMET`/`CHESTPLATE`/`LEGGINGS`/`BOOTS` overrides that take their own `PATTERN` and `MATERIAL`.
- `SHIELDS.<id>`: `NAME`, `BASE-COLOR` and `LAYERS` as `COLOR:pattern` (bottom to top, max 6).

Each preset needs `zpp.cosmetics.preset.trim.<id>` or `zpp.cosmetics.preset.shield.<id>`. The file is never overwritten by updates; delete it to get the bundled presets back. Manual changes apply after a restart.

Admins with `zpp.practice.preset` can add presets in-game with `/practice preset add`, which applies immediately. Rename the item in your hand with `/practice rename <name>` first; that name becomes the preset `NAME` and its plain text the preset id. Holding a shield with a base color or patterns (max 6) saves a shield preset. Otherwise the trims of your worn armor are saved (each piece keeps its own trim; pieces without one use the first piece's trim), or, if you wear no trimmed armor, the trim of the held armor piece for all four pieces; the held item becomes the preset icon. An existing id is never overwritten.

## Party leave confirmation

With `PARTY.LEAVE-CONFIRMATION: true` (default), the party leave item opens an Approve/Cancel menu before the player leaves, so a misclick doesn't drop them from the party. Set it to `false` to leave instantly. `/party leave` always leaves instantly. The menu uses `GUIS.VALIDATION-GUI` in `guis.yml`.

## Arena reset

While a build arena resets (matches between rounds and FFA arenas every `FFA.ROLLBACK.SECONDS`), players and spectators see a "Resetting" title with the progress. Turn it off with `MATCH-SETTINGS.ROLLBACK.PROGRESS-TITLE: false`. The text is `ARENA-RESET` in language.yml. In matches, spectators are moved to the arena's spectator location and frozen until the reset is done.

With `FFA.ROLLBACK.FREEZE-DURING-RESET: true` (default `false`), an FFA reset teleports players to the spawn points and spectators to the spectator location. Everyone is frozen until the reset is done, players are hidden from each other, and they can't take damage, build or throw projectiles. `FFA.ROLLBACK.TELEPORT-TO-SPAWN` still teleports players to spawn once it is done.

## FFA kit switching

Players switch kits in an FFA arena with `/ffa kit`. `FFA.KIT-SWITCH-COOLDOWN` (seconds, default `0` = off) makes them wait that long after a switch before switching again. While combat-tagged, `/ffa kit` is blocked as well when `FFA.COMBAT-LOG.BLOCK-KIT` is `true`.

## Kit editor

`KIT-EDITOR.EDITABLE-ARMOR` (default `false`): when `false`, players can't move or replace the armor shown in the kit editor, and their custom kits always use the ladder's armor (also kits saved before). Set it to `true` to let players change armor pieces.

The `/editor` ladder list can be split into category tabs. Add categories under `GUIS.KIT-EDITOR.LADDER-SELECTOR.CATEGORIES` in `guis.yml`. Each one needs `SLOT` (0-8, the top row) and `LADDERS` (ladder names, shown in that order), and can set `DISPLAY-NAME`, `ICON-MATERIAL` and `SELECTED-ICON-MATERIAL`. Editable ladders that aren't in any category go to the `OTHER-CATEGORY` tab (turn it off with `ENABLED: false`). Categories without an editable ladder are hidden. With `CATEGORIES: {}` (default) the menu lists every ladder on plain pages. The tab icons use `ICONS.CATEGORY` and `ICONS.SELECTED-CATEGORY` (`%category%`, `%ladders%`), and the title can use `%category%`. Your categories are kept when `guis.yml` auto-updates.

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
