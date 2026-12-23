---
description: Configuration for matches, events, arenas, spectators, and sidebars.
---

# Matches and Arenas

Use this page for match behavior, event defaults, spectator options, arena features, and match-related commands.

## Bot practice

Bot limits (`LIMITS.*`) and difficulty are set in the ZPP-Bots config (`plugins/ZPPBots/config.yml`), not in this file. Messages are under `BOT-PRACTICE` in `language.yml`. See [Bot Practice](../../setup-guides/bot-practice.md).

## Match commands

- `MATCH-SETTINGS.START-COMMAND.<LADDER>` runs console commands for that ladder. Write the ladder name in uppercase (e.g. `GAPPLE`). The `MATCH` list runs when a match starts and the `ROUND` list runs at the start of each round. `%player%` is replaced with each fighter's name.
- `MATCH-SETTINGS.END-COMMAND.DUEL.UNRANKED` and `MATCH-SETTINGS.END-COMMAND.DUEL.RANKED` have `WINNER-COMMANDS` and `LOSER-COMMANDS` lists, run from console when a duel ends. In `WINNER-COMMANDS`, `%player%` is the winner. In `LOSER-COMMANDS`, `%player%` is the loser. `%opponent%` is the other player.
## Command filter

`COMMAND-FILTER` limits which commands players can use while in a match, FFA or event. It is off by default (`ENABLED: false`).

- `MODE: WHITELIST` allows only ZonePractice commands and the commands in `COMMANDS`.
- `MODE: BLACKLIST` blocks only the commands in `COMMANDS`.
- List command names without `/`. Aliases must be listed separately. Namespaced commands (`plugin:command`) are matched by the part after the colon.
- Players with `zpp.bypass.commands` are not filtered. Spectators are not filtered.

The whitelist also includes ZonePractice's dynamically registered `/leave` and private-message commands. `/leave` needs no permission, but requires `MATCH-SETTINGS.LEAVE-COMMAND.ENABLED: true`; duel leave behavior still follows `MATCH-SETTINGS.LEAVE-COMMAND.WEIGHT-CLASS` (`UNRANKED: true` and `RANKED: false` by default). An explicit `BLACKLIST` entry for `leave` can still block it.
## Event defaults

`EVENT.AUTO-EVENTS` (default `true`) turns scheduled events on or off. Each event type has an `AUTO-EVENTS` list of start times in 24-hour `HH:mm` format. By default an LMS event starts at `18:30` every day (`EVENT.LMS.AUTO-EVENTS`).

Each default event winner command gives 3 extra ranked matches (`practice ranked add %player% 3`). OITC also runs `eco give %player% 10`, which needs an economy plugin that provides the `eco` command. See the [event setup guide](../../setup-guides/event-setup.md).

## Countdown skip

`MATCH-SETTINGS.SNEAK-TO-SKIP-COUNTDOWN` (default `true`) lets fighters skip the match and round start countdown. When every fighter sneaks during the countdown, it ends early. Bot matches are not affected.

## Tab list strikethrough

`MATCH-SETTINGS.STRIKE-DEAD-PLAYERS-IN-TAB` (default `true`) shows an eliminated player's name with a strikethrough in the tab list while the match runs. The team color, prefix and suffix stay the same. The strikethrough clears when the next round starts or the match ends.

## Spectator menu

`SPECTATOR-SETTINGS` in config.yml controls what the spectator menu lists:

- `SPECTATOR-MENU`: turns the spectator menu on or off.
- `SPECTATOR-MENU-FFA` (default `true`): when `false`, FFA arenas are not listed and the random spectate item never picks one. Lines that contain `%spectators%` are also removed from the FFA game sidebars (`FFA.GAME` in sidebar.yml).
- `SPECTATOR-MENU-EVENTS` (default `true`): when `false`, events are not listed.

With both off, the menu lists only matches.

`SPECTATOR-SETTINGS.MATCH-GAMEMODE` (default `SURVIVAL`) sets the game mode of match spectators. With `SPECTATOR`, they use Minecraft's spectator mode and can fly through blocks. Their hotbar items can't be used directly there, so double-tapping sneak opens them as a menu. Spectator mode's own teleport menu only teleports inside the watched arena.

The Fighters menu shows both teams side by side in Party Split and Party vs Party (team 1 left, team 2 right, with alive counts on top); Party FFA lists everyone inside a border. Eliminated fighters show as skulls and can't be teleported to. Its items are in `GUIS.SPECTATOR-TARGETS` in guis.yml. Players eliminated from a party match that keeps going get the Fighters item in their hotbar (`SPECTATOR.MATCH.ELIMINATED-TARGETS` in inventories.yml, slot `4`, on by default).

## Queue head icons

`QUEUE.HEAD-ICON.ENABLED` in `config.yml` is `false` by default. Set it to `true` to show the ladder's configured item above players in ordinary ranked and unranked ladder queues. Multi-queue icons rotate every 2 seconds. Lobby and queued players who can see the queued player also see the icon, which follows the player's head. Icons are removed when the queue ends, a match starts, the player quits, or the plugin disables. Custom-kit queues have no ladder item and are excluded. Restart the server to apply this setting. Other plugins can show the same ladder with `%zpp_queue_ladder%` (see PlaceholderAPI).

## Legacy combat options

Two per-ladder toggles are in the ladder settings under Health & Combat. Both are off by default.

- **Legacy Pearl Velocity:** landing an ender pearl stops your momentum (pre-1.21.2 behavior).
- **Legacy Blast Protection:** only the single highest Blast Protection armor piece reduces explosion knockback, with no stacking. Damage reduction is unchanged.

They apply in duels, party matches, bot matches and FFA on that ladder, but not in events.

## State action bars

Set `ACTION-BAR.ENABLED` in `config.yml` to `true` to show a state message. It is `false` by default. Edit the messages under `ACTION-BAR` in `language.yml`:

| Key | Profile state |
| --- | --- |
| `LOBBY` | Lobby |
| `QUEUE` | Searching in a queue |
| `MATCH-DUEL` | Playing a duel |
| `MATCH-PARTY_FFA` | Playing a party FFA match |
| `MATCH-PARTY_SPLIT` | Playing a party split match |
| `MATCH-PARTY_VS_PARTY` | Playing a party vs party match |
| `MATCH-BOT` | Playing a bot match |
| `SPECTATE` | Spectating |
| `FFA` | Playing in FFA |
| `EVENT` | Playing in an event |
| `STAFF_MODE` | Staff mode |

Match messages are per match type. Each one supports the same placeholders as that match type's sidebar lines, for example `%your_player_head%`, `%roundsNumber%` and `%enemyRoundsNumber%` in duels (see the placeholder table below). Set an individual message to an empty string to disable it. Messages can use `%player%` and installed PlaceholderAPI placeholders. They refresh once per second. Queue search messages, cooldowns, combat, setup, and tracker alerts have higher priority; the state message resumes afterward. Editors and players with `OFFLINE` status do not receive a state message. Restart the server to apply changes.

`ACTION-BAR.MACE-DAMAGE.ENABLED` (default `true`) displays the damage dealt by a mace smash (`ACTION-BAR.MACE-DAMAGE` in `language.yml`, using `%damage%`) for `ACTION-BAR.MACE-DAMAGE.DURATION-SECONDS` seconds (default `2`) during matches, bot matches, and FFA.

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
## Pillars of Fortune

`PILLARS.EVERYTHING` in config.yml sets the item pool of Pillars ladders with Everything Mode on. `BLOCK-AMOUNT` (default `1`) is the stack size for blocks. `BLACKLIST` lists items that are never given: material names, with `*` as a wildcard (for example `*_SPAWN_EGG`). Item interval and items per drop are set per ladder in the ladder Settings GUI.

Start Moving is always enabled for Pillars of Fortune: players can move during the start countdown. The toggle is not shown in the ladder Settings GUI, and older `settings.startmove: false` values are ignored.
## Randomizer

Randomizer ladders have no config.yml keys. Their pool is stored in the ladder file as `randomizer-pool` (ladder name → weight, edited in the Randomizer Kit Pool GUI). `settings.randomizer.shared-kit` holds the Same Kit For Everyone toggle.

Messages are in `language.yml`: `MATCH.RANDOMIZER-KIT` (`%kit%`, the kit name sent to each player at the start of a round), `LADDER.STATUS-CHANGE.RANDOMIZER.NO-POOL` and `LADDER.LADDER-TYPES.RANDOMIZER`.
## Arena gates

`ARENA.GATES` in config.yml controls the gate animations. Gates themselves are marked per arena with the setup wand (see [Arena setup](../../setup-guides/arena-setup.md#gates)).

- `DEFAULT-ANIMATION` (default `SINK`): animation for arenas without their own. `INSTANT`, `SINK`, `RISE`, `SHRINK`, `DOORS`, `SHATTER`, `WAVE` or `RANDOM`.
- `DURATION` (default `20`): animation length in ticks (20 ticks = 1 second), 5-100.
- `PARTICLES` (default `true`): block particles for `INSTANT`, `SHATTER` and `WAVE`.
- `MAX-BLOCKS` (default `256`): maximum blocks in one gate.

The opening sound is `SOUNDS.ARENA_GATE_OPEN`.
## Item pickup and protected blocks

The ladder's Item Pickup setting (ladder setup → settings) has four modes: Enabled (everything), Disabled (nothing), Player Drops (only items a player dropped, for example a sword dropped with Q; block and explosion drops stay unpickable) and Whitelist (only the materials below). Ladders saved with the old on/off toggle load as Enabled (on) or Whitelist (off).

- `MATCH-SETTINGS.ITEM-PICKUP-WHITELIST` (default `[]`): materials players can pick up on ladders in Whitelist mode, e.g. `[DIAMOND_SWORD, ARROW]`.
- `ARENA.PROTECTED-BLOCKS` (default `[]`): arena block materials that never break in matches and FFA, even when the ladder's Break All Blocks setting is on or explosions can destroy blocks on a blowable map, e.g. `[BEDROCK, OAK_FENCE]`. Blocks placed by players are not affected.
## Arena chunk loading

Idle arenas keep no chunks loaded, so the number of arenas and copies does not cost memory. When a match is about to start, ZonePractice loads the chunks around its spawns in the background and starts the match once they are loaded (at most 10 seconds, then the start is cancelled). Bot matches load their whole arena first. Rollbacks load only the chunks they restore. Arenas whose spawn chunks are still loaded are picked a little more often, and joining a queue loads a likely arena ahead of time.

- `ARENA.VIEW-DISTANCE` (default `-1`): view distance for worlds that hold arenas, 2-32. Lower values mean fewer loaded chunks per player in matches. `-1` keeps the server's value.
- `ARENA.SIMULATION-DISTANCE` (default `-1`): simulation distance for those worlds, 2-32. `-1` keeps the server's value.
## Party leave confirmation

With `PARTY.LEAVE-CONFIRMATION: true` (default), the party leave item opens an Approve/Cancel menu before the player leaves, so a misclick doesn't drop them from the party. Set it to `false` to leave instantly. `/party leave` always leaves instantly. The menu uses `GUIS.VALIDATION-GUI` in `guis.yml`.
## Arena reset

While a build arena resets (matches between rounds and FFA arenas every `FFA.ROLLBACK.SECONDS`), players and spectators see a "Resetting" title with the progress. Turn it off with `MATCH-SETTINGS.ROLLBACK.PROGRESS-TITLE: false`. The text is `ARENA-RESET` in language.yml. In matches, spectators are moved to the arena's spectator location and frozen until the reset is done.

With `FFA.ROLLBACK.FREEZE-DURING-RESET: true` (default `false`), an FFA reset teleports players to the spawn points and spectators to the spectator location. Everyone is frozen until the reset is done, players are hidden from each other, and they can't take damage, build or throw projectiles. `FFA.ROLLBACK.TELEPORT-TO-SPAWN` still teleports players to spawn once it is done.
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
## Arena world difficulty

New arena worlds (`arenas`, `arenas_copy` and `<world>_copy`) start with the main world's difficulty. To change it, run `/execute in minecraft:arenas run difficulty <level>` (also `minecraft:arenas_copy` and the `<world>_copy` worlds). The plugin keeps that value across restarts on every supported version. `difficulty=` in server.properties only applies when the main world is first generated.
