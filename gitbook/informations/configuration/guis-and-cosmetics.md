---
description: Configuration for player GUIs, cosmetics, and kit editing.
---

# GUIs and Cosmetics

Use this page to configure cosmetic menus, GUI items and slots, player settings buttons, and kit editor categories.

## Cosmetics menu text

All text in the cosmetics menus (hub, lobby items, death effects, armor trims, shields) is in `guis.yml` under `GUIS.COSMETICS`. Set a single lore line to `""` to hide it.
## Lobby cosmetics

Players pick a lobby cosmetic in `/cosmetics` → Lobby Items: None, Elytra (elytra and 64 refilling rockets, usable only while gliding with a 1-second cooldown), Wind Charge (comes with an elytra), Trident or Spear (left- or right-click lunge, once per jump; see `LEFT-CLICK-TRIGGER`). `PLAYER.LOBBY-COSMETICS.DEFAULT-LOBBY-COSMETIC` (default `NONE`) sets the cosmetic for players who never picked one. The default cosmetic needs no permission; every other option needs `zpp.cosmetics.lobby.<type>` (default: op).

`PLAYER.LOBBY-COSMETICS.SLOTS` sets where `ROCKETS`, `WIND_CHARGE`, `TRIDENT` and `SPEAR` go: `OFF_HAND` or a hotbar slot `0`-`8`. With `PLAYER.LOBBY-COSMETICS.PLAYER-SWAP: true`, players can press F to move their cosmetic item between the off hand and the hotbar; the choice is saved. With `PLAYER.LOBBY-COSMETICS.LEFT-CLICK-TRIGGER: false` (default `true`), Trident and Spear lunge on right-click only, so players who left-click an NPC are not launched.
## Public party lobby item

The Join Public Party item is hidden by default. In `inventories.yml`, `LOBBY-BASIC.NORMAL.PARTY-JOIN.SLOT` defaults to `-1`; set it to a free hotbar slot from `0` to `8` to show it. Players still need `zpp.party.joinpublic` to join a public party. Existing slot choices are preserved when `inventories.yml` updates; set the slot to `-1` manually to hide the item on an existing server.
## Rematch item

After a duel, both players get a rematch item in their lobby inventory (`LOBBY-BASIC.NORMAL.REMATCH` in `inventories.yml`). Set `OPPONENT-HEAD: true` to show it as the opponent's player head instead of `MATERIAL`. Its `NAME` and `LORE` support `%opponent%` (the opponent's name) and `%opponent_head%` (the opponent's head shown inside the text). After bot practice, when `MATCH-SETTINGS.REMATCH.ENABLED` is on, the player gets the same item for 60 seconds; there `%opponent%` is `BOT-PRACTICE.REMATCH-OPPONENT` from `language.yml`, and a click starts the same bot match again. See [Bot Practice](../../setup-guides/bot-practice.md).

## Player head textures

Items set with `MATERIAL: PLAYER_HEAD` can show a custom skin with an optional `TEXTURE` key: a Base64 texture value (for example from minecraft-heads.com) or a skin URL (`https://textures.minecraft.net/texture/...`). This works for hotbar items in `inventories.yml`, including `EXTRA` items, and for items in `guis.yml` and `config.yml` that are set with `NAME`/`MATERIAL`/`LORE`. It is ignored for other materials.

## Duel start message placeholders

`MATCH-START-UNRANKED` and `MATCH-START-RANKED` in `language.yml` also support `%your_player_head%` and `%enemy_player_head%`. Each player sees their own head and their opponent's.
## Player settings custom buttons

Add buttons to the `/settings` GUI under `GUIS.PLAYER-SETTINGS.CUSTOM-ITEMS` in `guis.yml`. Each entry takes `SLOT` (0-based, can replace a built-in button), `NAME`, `MATERIAL`, `LORE`, an optional `PERMISSION`, `EXECUTOR` (`PLAYER` or `CONSOLE`), `COMMAND` (no leading slash, `%player%` is the clicker's name) and `CLOSE-ON-CLICK`. Set the GUI size with `GUIS.PLAYER-SETTINGS.ROWS` (1-6) and move or hide (`-1`) the built-in buttons with `GUIS.PLAYER-SETTINGS.SLOTS`. Custom entries are kept when `guis.yml` auto-updates.

A button can also show an on/off setting of another plugin in one slot. This needs PlaceholderAPI and a placeholder that tells the current value:

```yaml
MY-TOGGLE:
  SLOT: 32
  PLACEHOLDER: "%someplugin_setting%"
  ENABLED-VALUE: "true" # the setting is on when the placeholder gives this; keep the quotes
  STATES:
    ENABLED: # shown while the setting is on
      NAME: "<gray>Some Setting: <green>Enabled"
      MATERIAL: LIME_DYE
      COMMAND: "someplugin setting false"
      CLOSE-ON-CLICK: false
    DISABLED:
      NAME: "<gray>Some Setting: <red>Disabled"
      MATERIAL: GRAY_DYE
      COMMAND: "someplugin setting true"
      CLOSE-ON-CLICK: false
```

Each state takes the same keys as a normal button, except `SLOT`. The placeholder is read when the menu opens, on every click and shortly after it. Any other value, or a missing placeholder, counts as off. `ENABLED: false` next to `SLOT` hides the button. Servers that already have a `guis.yml` do not get the `TOGGLE-EXAMPLE` entry, because custom entries are never changed by updates.

Addon cosmetic categories appear in the `/cosmetics` hub below the built-in buttons. To put one in a fixed slot, add `<category id>: <slot>` under `GUIS.COSMETICS.HUB.ADDON-SLOTS` in `guis.yml` (for example `zppbadges: 22`). Slots are 0-based; 10, 12, 14 and 16 are taken by the built-in buttons. The hub grows to fit the highest slot, up to 6 rows. Categories without an entry fill the remaining slots, and the entries are kept when `guis.yml` auto-updates.

The FFA ladder selector, which opens when an FFA arena has more than one ladder, has its size in `GUIS.FFA.LADDER-SELECTOR.ROWS` (1-6) in `guis.yml`. To put a ladder in a fixed slot, add `<ladder name>: <slot>` under `GUIS.FFA.LADDER-SELECTOR.LADDER-SLOTS` (for example `NoDebuff: 11`). Slots are 0-based. Ladders without an entry fill the first free slots, and the entries are kept when `guis.yml` auto-updates. A change to `ROWS` needs a server restart.

## Ladder selectors (Duel, Party, Bot Practice, Kit Editor)

`/duel`, party game selectors (Party Split, Party FFA, Party vs Party), bot practice ladder selection, and `/editor` (premade kit editor) all share the unranked queue layout: size, ladder slots, categories, and the quick-match slot come from `QUEUE.UNRANKED.SELECTOR-GUI` in `config.yml`.
- `/duel` titles and icons are in `GUIS.DUEL-GUI` (`guis.yml`).
- Party and Bot Practice selector titles and icons are in `GUIS.SELECTORS.LADDER-SELECTOR` (`guis.yml`).
- `/editor` ladder selector title and icons are in `GUIS.KIT-EDITOR.LADDER-SELECTOR` (`guis.yml`).
- In Party, Bot Practice, and `/editor`, any valid ladder not listed in a category is automatically placed into remaining free ladder slots on the first category page. The bottom-right slot in Duel and Party selectors opens your selected custom kit.
- In `/duel`, the arena selector (`GUIS.SELECTORS.ARENA-SELECTOR` in `guis.yml`) supports filtered random arena selection: right-click arenas to toggle them in a subset (`ARENA-ICON.DUEL-LORE` / `ARENA-ICON.DUEL-SELECTED-LORE`), then left-click `FILTERED-RANDOM-ARENA` (slot 49) to pick randomly among the selected arenas (right-click slot 49 to clear).
- **Duel Settings** (`GUIS.DUEL-SETTINGS` in `guis.yml`, `MATCH-SETTINGS.DUEL.SETTINGS` in `config.yml`): players with `zpp.duel.settings` (or party leaders with `zpp.party.settings`) can open the Duel Settings menu from the round selector to override ladder/arena defaults for that match. Only settings that logically apply to the selected ladder and match type are shown (for example, build settings are hidden on non-build ladders, health/damage settings are hidden on Sumo/Boxing/Spleef, Final Border Size only appears once World Border Time is above `0s`, and Siphon only appears on respawnable ladders or party matches). Admins can toggle duel settings on or off per ladder from the ladder's Settings GUI (`settings.duel-settings`), toggle them globally for duels, parties, or player custom kits (`MATCH-SETTINGS.DUEL.SETTINGS.ENABLED`, `PARTY-ENABLED`, `CUSTOM-KIT-ENABLED`), enable/disable individual settings under `MATCH-SETTINGS.DUEL.SETTINGS.ALLOWED-SETTINGS`, and add custom command buttons under `GUIS.DUEL-SETTINGS.CUSTOM-ITEMS` (preserved across config updates).

## Kit editor

In `guis.yml` under `GUIS.KIT-EDITOR.EDITOR-MENU`, you can customize the `/editor` menu:
- `ROWS` (1–6, default `3`): menu size.
- `ICONS.PREMADE-LADDER.SLOT` (default `11`): 0-based inventory slot for the Premade Ladder editor button.
- `ICONS.PLAYER-LADDER.ENABLED` (default `true`): set to `false` to hide the Own Ladder / custom kits button from `/editor` without deleting players' saved kits.
- `ICONS.PLAYER-LADDER.SLOT` (default `15`): 0-based inventory slot for the Own Ladder button.

`KIT-EDITOR.EDITABLE-ARMOR` (default `false`): when `false`, players can't move or replace the armor shown in the kit editor, and their custom kits always use the ladder's armor (also kits saved before). Set it to `true` to let players change armor pieces.

`KIT-EDITOR.ALLOW-ITEM-REMOVAL` (default `false`): when `false`, players can only rearrange items in the kit editor; dropping items (Q, clicking outside the window) and shift-clicking them into the editor's top row are blocked. Set it to `true` to let players remove items from their custom kits.

In the player custom kit editor (`playerkit.yml`), the item picker includes a **More Items** tab (`MORE-ITEMS`) with respawn anchors, beds, utility items, and extra blocks alongside Armor, Weapons & Tools, Bows & Arrows, Potions, Food, Blocks, and Shulker Boxes.
## Cosmetic presets

`cosmetic-presets.yml` defines pre-made designs players pick in `/cosmetics` (Presets button in the armor trim and shield menus). A selected preset overrides the player's own design until they pick "Use My Own Design" or edit their own design.

- `ARMOR-TRIMS.<id>`: `NAME`, `ICON`, `PATTERN` and `MATERIAL` (trim ids such as `eye` and `gold`) for every piece, with optional `HELMET`/`CHESTPLATE`/`LEGGINGS`/`BOOTS` overrides that take their own `PATTERN` and `MATERIAL`.
- `SHIELDS.<id>`: `NAME`, `BASE-COLOR` and `LAYERS` as `COLOR:pattern` (bottom to top, max 6).

Each preset needs `zpp.cosmetics.preset.trim.<id>` or `zpp.cosmetics.preset.shield.<id>`. The file is never overwritten by updates; delete it to get the bundled presets back. Manual changes apply after a restart.

Admins with `zpp.practice.preset` can add presets in-game with `/practice preset add`, which applies immediately. Rename the item in your hand with `/practice rename <name>` first; that name becomes the preset `NAME` and its plain text the preset id. Holding a shield with a base color or patterns (max 6) saves a shield preset. Otherwise the trims of your worn armor are saved (each piece keeps its own trim; pieces without one use the first piece's trim), or, if you wear no trimmed armor, the trim of the held armor piece for all four pieces; the held item becomes the preset icon. An existing id is never overwritten.
