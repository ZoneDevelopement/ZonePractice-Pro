---
description: Configuration for player behavior, groups, queues, and ranked progression.
---

# Players and Queues

Use this page for player-facing behavior, permission groups, queue selectors, ranked requirements, and chat or lobby settings.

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

### Queue selector categories

Ranked and unranked queue selectors have separate category configuration in `config.yml`:

- `QUEUE.UNRANKED.SELECTOR-GUI`
- `QUEUE.RANKED.SELECTOR-GUI`

Each path has `CATEGORY-SELECTOR-SLOTS`, which maps each category key to the inventory slot for its category button, and `CATEGORIES`, which defines the categories. A category's `LADDERS` list controls which ladders appear in it and their order. Names match ladder names without regard to case. A ladder must also have the `DUEL` match type to appear in queues.

For example, add a category under the unranked selector like this:

```yaml
QUEUE:
  UNRANKED:
    SELECTOR-GUI:
      CATEGORY-SELECTOR-SLOTS:
        PVP: 3
      CATEGORIES:
        PVP:
          DISPLAY-NAME: "PVP"
          ICON-MATERIAL: DIAMOND_SWORD
          SELECTED-ICON-MATERIAL: NETHERITE_SWORD
          ICON-DISABLED: false
          LADDERS:
            - "SWORD"
            - "BUILDUHC"
          LADDER-SLOTS:
            - 20
            - 21
```

`DISPLAY-NAME` is shown on the category button. `ICON-MATERIAL` and `SELECTED-ICON-MATERIAL` set its normal and selected icons; `ICON-DISABLED: true` hides that category's selector button. The optional category `LADDER-SLOTS` list sets the inventory positions for ladders in that category. If it is omitted, the selector's shared `SELECTOR-GUI.LADDER-SLOTS` list is used. The number of ladders that can be displayed is limited by the available ladder slots, even if `LADDERS` contains more names.

Every category needs a matching entry in `CATEGORY-SELECTOR-SLOTS`, and its category button and ladder buttons need available, non-overlapping inventory slots. To offer a category in both queue types, repeat its slot mapping and category definition under both the `UNRANKED` and `RANKED` paths. To offer a ladder in both, list it in both category definitions.

Category button text and lore are customizable in `guis.yml` at `GUIS.QUEUE.UNRANKED-GUI.ICONS.CATEGORY-SELECTOR` and `...SELECTED-CATEGORY-SELECTOR`, with corresponding paths under `GUIS.QUEUE.RANKED-GUI`. These templates support `%category%`, `%category_ladders%` (the category's ladder names), and `%weight_class%`. The queue window title templates, `GUIS.QUEUE.UNRANKED-GUI.TITLE` and `GUIS.QUEUE.RANKED-GUI.TITLE`, also support `%category%`.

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
