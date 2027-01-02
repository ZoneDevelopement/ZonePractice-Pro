---
description: Configuration for player behavior, groups, queues, and ranked progression.
---

# Players and Queues

Use this page for player-facing behavior, permission groups, queue selectors, ranked requirements, and chat or lobby settings.

## Groups

A player gets the group with the highest `WEIGHT` for which they have the permission `zpp.group.<name>` (name in lowercase). Players with no group permission get the lowest-weight group (`DEFAULT`). Ops always get the highest-weight group (`ADMIN` by default). Groups are loaded at startup, so restart after editing `groups.yml`.

Each group sets:

- `UNRANKED-PER-DAY` and `RANKED-PER-DAY`: daily unranked and ranked match limits. They reset every day at 23:59:59 server time while `ADMIN-SETTINGS.DAILY-LIMIT-RESET` is `true` (default).
- `EVENT-START-PER-DAY` and `PARTY-BROADCAST-PER-DAY`: events the player can start and party broadcasts the player can send per day. `-1` = unlimited (applies to all four daily limits).
- `PARTY-MEMBER-LIMIT`: maximum party size.
- `CUSTOM-KIT` and `MODIFIABLE-KIT-PER-LADDER`: custom kit counts. `CUSTOM-KIT: 0` disables `/editor`. Values above 5 (`CUSTOM-KIT`) or 4 (`MODIFIABLE-KIT-PER-LADDER`) are set to 0.
- `CHAT-FORMAT`: chat format, used when `PLAYER.GROUP-CHAT.ENABLED` is `true`.
- `LOBBY-NAMETAG`: `PREFIX`, `NAME`, `SUFFIX` and `SORT-PRIORITY` for lobby nametags.

The group line in the sidebar is set under `GROUP-EXTENSIONS` in `sidebar.yml`.

The default group has `EVENT-START-PER-DAY: 0` and `PARTY-BROADCAST-PER-DAY: 0`, so its players cannot start events or send party broadcasts until you raise these values.
## Queues and ranked

### Ranked and unranked queue switches

`config.yml` has two switches, `QUEUE.RANKED.ENABLED` and `QUEUE.UNRANKED.ENABLED` (both default `true`).

- When a mode is off, its queue command, queue GUI entries, lobby hotbar item, sidebar lines, placeholders and leaderboards disappear or are rejected. Elo holograms are hidden while ranked is off and come back when it is turned on again; a reload is enough for holograms, the lobby hotbar needs a restart.
- Stored data is never changed: ladder weight classes, Elo and stats stay as they are, so turning the mode back on restores everything.
- Duels and party matches are not affected by either switch.
- If both are `false`, a warning is logged and unranked stays enabled.
- With ranked off, divisions count by wins: each division's WINS requirement is used instead of its ELO requirement. The ranked requirement message is not sent.
- The custom kit queue goes with unranked: with unranked off, the custom kit editor offers the ranked kit only, and duels, party and bot matches use the ranked custom kits for ladders that support ranked.
- Changing these switches needs a server restart for the lobby hotbar items; a reload does not rebuild them.

### Queue selector categories

Ranked and unranked queue selectors have separate category configuration in `config.yml`:

- `QUEUE.UNRANKED.SELECTOR-GUI`
- `QUEUE.RANKED.SELECTOR-GUI`

Each path has `CATEGORY-SELECTOR-SLOTS`, which maps each category key to the inventory slot for its category button, and `CATEGORIES`, which defines the categories. A category's `LADDERS` list controls which ladders appear in it and their order. Names match ladder names without regard to case. A ladder must also have the `DUEL` match type to appear in queues.

`PVP` and `MINIGAMES` are editable defaults, not fixed category types. Use any category keys you want. The first configured category opens directly, so it can contain the main ladder buttons while category tabs open additional pages. There is no separate category-only landing screen.

The following opt-in layout puts the ranked/unranked switch in the top row, direct queues in rows 2 and 3, and extra category tabs in row 4. Merge these settings into your existing `config.yml`; do not replace the whole file. Keep or adapt existing category definitions and ladder names as needed. Configure **both** queue modes; the example repeats the layout so switching modes keeps the same pages.

```yaml
QUEUE:
  COMBINED:
    ENABLED: true
    DEFAULT-GUI: UNRANKED
    SWITCH-ENABLED: true
  UNRANKED:
    SELECTOR-GUI:
      SIZE: 6
      QUICK-MATCH-ENABLED: true
      QUICK-MATCH-SLOT: 45
      SWITCH-MODE-SLOT: 4
      BOT-PRACTICE-ENABLED: true # Shows the Bot Practice icon; a filler item is shown while bot practice is unavailable.
      BOT-PRACTICE-SLOT: 47
      BOT-PRACTICE-COMMAND: "botpractice" # Run by the player on click, without the slash.
      LADDER-SLOTS: [10, 11, 19, 20]
      CATEGORY-SELECTOR-SLOTS:
        HOME: 0
        COMPETITIVE: 27
        FUN: 28
      CATEGORIES:
        HOME:
          DISPLAY-NAME: "Home"
          ICON-MATERIAL: BOOK
          SELECTED-ICON-MATERIAL: ENCHANTED_BOOK
          ICON-DISABLED: false
          LADDERS: [SWORD, AXE, NETHERITEPOTION, DIAMONDPOTION]
          LADDER-SLOTS: [10, 11, 19, 20]
        COMPETITIVE:
          DISPLAY-NAME: "Competitive"
          ICON-MATERIAL: BOOK
          SELECTED-ICON-MATERIAL: ENCHANTED_BOOK
          ICON-DISABLED: false
          LADDERS: [BUILDUHC, ARCHER]
          LADDER-SLOTS: [21, 22]
        FUN:
          DISPLAY-NAME: "Fun"
          ICON-MATERIAL: BOOK
          SELECTED-ICON-MATERIAL: ENCHANTED_BOOK
          ICON-DISABLED: false
          LADDERS: [SUMO, SPLEEF]
          LADDER-SLOTS: [30, 31]
  RANKED:
    SELECTOR-GUI:
      SIZE: 6
      QUICK-MATCH-ENABLED: true
      QUICK-MATCH-SLOT: 45
      SWITCH-MODE-SLOT: 4
      BOT-PRACTICE-ENABLED: true # Shows the Bot Practice icon; a filler item is shown while bot practice is unavailable.
      BOT-PRACTICE-SLOT: 47
      BOT-PRACTICE-COMMAND: "botpractice" # Run by the player on click, without the slash.
      LADDER-SLOTS: [10, 11, 19, 20]
      CATEGORY-SELECTOR-SLOTS:
        HOME: 0
        COMPETITIVE: 27
        FUN: 28
      CATEGORIES:
        HOME:
          DISPLAY-NAME: "Home"
          ICON-MATERIAL: BOOK
          SELECTED-ICON-MATERIAL: ENCHANTED_BOOK
          ICON-DISABLED: false
          LADDERS: [SWORD, AXE, NETHERITEPOTION, DIAMONDPOTION]
          LADDER-SLOTS: [10, 11, 19, 20]
        COMPETITIVE:
          DISPLAY-NAME: "Competitive"
          ICON-MATERIAL: BOOK
          SELECTED-ICON-MATERIAL: ENCHANTED_BOOK
          ICON-DISABLED: false
          LADDERS: [BUILDUHC, ARCHER]
          LADDER-SLOTS: [21, 22]
        FUN:
          DISPLAY-NAME: "Fun"
          ICON-MATERIAL: BOOK
          SELECTED-ICON-MATERIAL: ENCHANTED_BOOK
          ICON-DISABLED: false
          LADDERS: [SUMO, SPLEEF]
          LADDER-SLOTS: [30, 31]
```

To use ender pearls for the switch, merge this into `guis.yml`, keeping any existing lore or other icon settings:

```yaml
GUIS:
  UNRANKED-GUI:
    ICONS:
      SWITCH-TO-RANKED:
        NAME: "<red>Switch to Ranked"
        MATERIAL: ENDER_PEARL
  RANKED-GUI:
    ICONS:
      SWITCH-TO-UNRANKED:
        NAME: "<green>Switch to Unranked"
        MATERIAL: ENDER_PEARL
```

Slots are zero-based: the top row is `0–8`, row 2 is `9–17`, and so on. `SIZE` is the number of rows (1–6). Keep category selectors, ladder slots, the enabled mode switch, and quick match in separate slots. Quick match reserves its configured slot even when disabled. The final slot is always reserved for the custom-kit entry or its filler (`53` with six rows). Navigation controls take priority over conflicting ladder slots, so conflicting ladders are omitted. Avoid placing controls on top of each other too.

`DISPLAY-NAME` is shown on the category button. `ICON-MATERIAL` and `SELECTED-ICON-MATERIAL` override its normal and selected icon materials. The `BOOK` / `ENCHANTED_BOOK` materials in the example make the category buttons books even if older category settings used swords or other icons. The book for **Custom Kit Queue** is a separate entry and does not open these categories.

`ICON-DISABLED: true` hides only that category's selector and does not reserve its slot against ladder clicks. Its page still exists; keep a visible `HOME` selector if players need to return to the first page. Every category needs a matching entry in `CATEGORY-SELECTOR-SLOTS`. The optional category `LADDER-SLOTS` overrides the selector's shared `LADDER-SLOTS`; the number of displayed ladders is limited by the available slots.

`HIDE-WHEN-SELECTED: true` (optional, default `false`) hides that category's selector while its own page is open, and frees the slot for one of its ladders. Use it for a category button placed inside another page's ladder grid, so it does not stay on screen after opening it.

`SELECTOR-SLOTS` (optional) moves or hides category selectors while this category's page is open. Map a category key to a slot, or to `-1` to hide it. Categories not listed use their `CATEGORY-SELECTOR-SLOTS` slot. A hidden selector frees its slot for this page's ladders. Example: on the `MINIGAMES` page, hide `PVP` and move `MINIGAMES` to slot 4:

```yaml
CATEGORIES:
  MINIGAMES:
    SELECTOR-SLOTS:
      PVP: -1
      MINIGAMES: 4
```

A ladder must support `DUEL` and the relevant ranked/unranked mode. It must be enabled and unfrozen to queue; `SHOW-DISABLED-LADDERS` can show disabled entries without making them queueable. Listing a ladder in both selectors does not enable both modes on that ladder automatically.

Category text and lore are in `guis.yml` at `GUIS.UNRANKED-GUI.ICONS.CATEGORY-SELECTOR` and `GUIS.UNRANKED-GUI.ICONS.SELECTED-CATEGORY-SELECTOR`, with corresponding paths under `GUIS.RANKED-GUI`. These templates support `%category%`, `%category_ladders%` (the category's ladder names), and `%weight_class%`. Window titles at `GUIS.UNRANKED-GUI.TITLE` and `GUIS.RANKED-GUI.TITLE` also support `%category%`. Restart after editing these configuration files.

- **Elo system:** `QUEUE.RANKED.ELO-SYSTEM.MODE` is `SKILL` (default), which uses the Elo formula with `K-FACTOR` (default `32`) as the most points at stake in one match. Beating a higher-rated player gives more points. `RANDOM` gives both players the same random change from `QUEUE.RANKED.ELO-CHANGE` (default `5-12`).
- **Elo cap:** `QUEUE.RANKED.ELO-SYSTEM.MAX-CHANGE` (default `25`) is the most Elo a player can gain or lose in one ranked match. `0` disables the cap.
- **Elo range:** while a player waits for a ranked match, the allowed Elo difference grows by `QUEUE.RANKED.ELO-RANGE-INCREASE` (default `20`) every `QUEUE.RANKED.ELO-RANGE-TIME` seconds (default `5`).
- **Ranked max ping:** `QUEUE.RANKED.MAX-PING` (default `300`). Players above this ping cannot join the ranked queue.
- **Combined queue:** `QUEUE.COMBINED.ENABLED` (default `false`) shows one queue item instead of separate ranked and unranked items. `DEFAULT-GUI` (`UNRANKED`) picks the GUI that opens first, and `SWITCH-ENABLED` (default `false`) turns on the switcher.
- **Multi-queue:** `QUEUE.MULTI.ENABLED` (default `true`) lets players with `QUEUE.MULTI.PERMISSION` (default `zpp.queue.multi`) queue for several ladders at once. `MAX-LADDERS` (default `3`) sets the limit. `-1` or `0` means unlimited.
## Divisions

`DIVISIONS.MIN-DIVISION-FOR-RANKED` (default `SILVER2`) is the lowest division that can join ranked queues. Use the config name from `divisions.yml`, not the full name. Players below it get the ranked requirement message. Players with `zpp.bypass.ranked.requirements` skip this check.

In `divisions.yml`, `REQUIRE.WINS` and `REQUIRE.ELO` (both default `true`) choose which requirements a division checks: the player must meet `REQUIREMENTS.WINS` and/or `REQUIREMENTS.ELO`. If both are `false`, wins are used.

### Promotion and defense series

With `SERIES.PROMOTION` or `SERIES.DEFENSE` on, a ranked duel can start a series instead of changing the division right away. Series only apply to ranked duels, need `REQUIRE.ELO: true`, and are off by default.

- **Promotion:** when your global Elo reaches the next division's Elo, you enter a promotion series. Your Elo stays just below the target until the series ends.
- **Defense:** when your global Elo drops below your division's Elo, you enter a defense series. Your Elo stays at the division's Elo until the series ends.
- **Ending a series:** win `WINS-NEEDED` matches to pass it. Lose more than `MAX-LOSSES` matches to fail it. A failed promotion or defense applies a bigger Elo loss.
- **Queue:** while in a series, you only meet players of the series division for the first `TARGET-DIVISION-QUEUE` seconds of a ranked search.

| Key | Default | Meaning |
|---|---|---|
| `SERIES.PROMOTION` | `false` | Reaching the next division's Elo starts a promotion series. |
| `SERIES.DEFENSE` | `false` | Dropping below your division's Elo starts a defense series. |
| `SERIES.WINS-NEEDED` | `3` | Wins needed to pass a series. |
| `SERIES.MAX-LOSSES` | `1` | Losses allowed; one more loss fails the series. |
| `SERIES.FAIL-ELO-MULTIPLIER` | `2.5` | The failing match takes this many times the normal Elo loss. |
| `SERIES.SUCCESS-BONUS-PERCENT` | `25` | Elo bonus on success, as a percent of the Elo gap between the division and the one below it. |
| `SERIES.TARGET-DIVISION-QUEUE` | `15` | Seconds in the ranked queue during which you only meet players of the series division. `0` turns this off. |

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
- `CHAT.USE-PREFIX-SUFFIX` (default `true`): ZonePractice adds group/profile prefixes and suffixes in server, party, and staff chat. Set to `false` to let LuckPerms or external chat plugins handle prefixes and suffixes.
- `PLAYER.GROUP-CHAT.ENABLED` (default `true`): chat uses the sender's group `CHAT-FORMAT`. It needs `CHAT.SERVER-CHAT-ENABLED`.
- `CHAT.ISOLATE-MATCH-CHAT` (default `true`): players in a match or FFA only see chat from fighters in their own fight (works even when `CHAT.SERVER-CHAT-ENABLED` is `false`).
- `PLAYER.DEFAULT-SETTINGS.SPECTATORMESSAGES` (default `false`): starting value of the **Spectator Messages** player setting. Players who turn it on in `/settings` (`zpp.settings.spectatormessages`) also see the chat of the spectators of their own match or FFA. It only matters while `CHAT.ISOLATE-MATCH-CHAT` is `true`.
## Nametags

`PLAYER.NAMETAG-MANAGEMENT.ENABLED` (default `true`): ZonePractice manages nametags (prefix, suffix and color) and the tab list. When TAB is installed, its nametags are hidden. Set it to `false` to leave nametags and the tab list to other plugins. This needs a restart.
## Lobby protection

`PLAYER.LOBBY-PROTECTION` controls what players can do in the lobby. Each key is `false` by default, which blocks that action: `allow-damage`, `allow-hunger`, `allow-velocity`, `allow-block-break`, `allow-block-place`, `allow-inventory-interact`, `allow-item-drop`, `allow-item-pickup` and `allow-lobby-interact`. Set a key to `true` to allow the action.

`allow-velocity: true` keeps knockback from hits while `allow-damage` is `false`. Block break and place, inventory, lobby interact and item pickup are also skipped for players with `zpp.admin`.
## Lobby respawn

- `PLAYER.LOBBY-INVENTORY-ON-RESPAWN` (default `false`): players who respawn into the lobby world get the lobby inventory, for example with Multiverse `respawnworld`. It replaces what they hold, so with `keepInventory` on, those items are lost. Only players in the lobby state, or coming from a non-practice world, are affected. Players in matches, FFA or events are not.
## Auto-queue

After a duel, auto-queue puts the player back in the same ladder and weight class. It needs all of these:

- `MATCH-SETTINGS.AUTO-QUEUE.ENABLED` (default `true`): server-wide switch.
- `PLAYER.DEFAULT-SETTINGS.AUTOQUEUE` (default `false`): starting value for players.
- `zpp.settings.autoqueue`: lets the player change the setting in `/settings`.

## World time

`PLAYER.DEFAULT-SETTINGS.WORLD-TIME` sets the starting world time for players (default `SERVER`). `SERVER` follows the server's real world time, so `/time set` is visible to players. `SUNRISE`, `DAY`, `SUNSET` and `NIGHT` pin the client time. Players can change it in `/settings` with `zpp.settings.worldtime`.
