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

Addon cosmetic categories appear in the `/cosmetics` hub below the built-in buttons. To put one in a fixed slot, add `<category id>: <slot>` under `GUIS.COSMETICS.HUB.ADDON-SLOTS` in `guis.yml` (for example `zppbadges: 22`). Slots are 0-based; 10, 12, 14 and 16 are taken by the built-in buttons. The hub grows to fit the highest slot, up to 6 rows. Categories without an entry fill the remaining slots, and the entries are kept when `guis.yml` auto-updates.

The FFA ladder selector, which opens when an FFA arena has more than one ladder, has its size in `GUIS.FFA.LADDER-SELECTOR.ROWS` (1-6) in `guis.yml`. To put a ladder in a fixed slot, add `<ladder name>: <slot>` under `GUIS.FFA.LADDER-SELECTOR.LADDER-SLOTS` (for example `NoDebuff: 11`). Slots are 0-based. Ladders without an entry fill the first free slots, and the entries are kept when `guis.yml` auto-updates. A change to `ROWS` needs a server restart.

## Duel ladder selector

`/duel` opens a category ladder selector with the same layout as the unranked queue selector: size, ladder slots, categories and the quick-match slot come from `QUEUE.UNRANKED.SELECTOR-GUI` in `config.yml`. Its title and icons are in `GUIS.DUEL-GUI` in `guis.yml`. Ladders must be in a category to show. The bottom-right slot opens your selected custom kit.

## Kit editor

`KIT-EDITOR.EDITABLE-ARMOR` (default `false`): when `false`, players can't move or replace the armor shown in the kit editor, and their custom kits always use the ladder's armor (also kits saved before). Set it to `true` to let players change armor pieces.

`KIT-EDITOR.ALLOW-ITEM-REMOVAL` (default `false`): when `false`, players can only rearrange items in the kit editor; dropping items (Q, clicking outside the window) and shift-clicking them into the editor's top row are blocked. Set it to `true` to let players remove items from their custom kits.

### Configure `/editor` ladder category tabs

The `/editor` ladder selector can group editable ladders into category tabs. Configure them under `GUIS.KIT-EDITOR.LADDER-SELECTOR.CATEGORIES` in `guis.yml`. Each category needs a top-row `SLOT` from `0` to `8` and a `LADDERS` list. Ladder names match without regard to case, and appear in the order listed. You can customize the tab's `DISPLAY-NAME`, `ICON-MATERIAL`, and `SELECTED-ICON-MATERIAL`.

For example:

```yaml
GUIS:
  KIT-EDITOR:
    LADDER-SELECTOR:
      CATEGORIES:
        PVP:
          DISPLAY-NAME: "<gold>PvP"
          SLOT: 3
          ICON-MATERIAL: DIAMOND_SWORD
          SELECTED-ICON-MATERIAL: NETHERITE_SWORD
          LADDERS:
            - "Sword"
            - "BuildUHC"
        MINIGAMES:
          DISPLAY-NAME: "<aqua>Minigames"
          SLOT: 5
          LADDERS:
            - "Sumo"
            - "Spleef"
```

Only categories containing at least one ladder the player can edit are shown. Editable ladders not assigned to a category appear in `OTHER-CATEGORY`, which is enabled by default; change its `SLOT` and other display options there, or set `ENABLED: false` to hide it. With `CATEGORIES: {}` (the default), the selector shows every editable ladder in a plain list. Category pages reserve both the top and bottom rows for navigation and have 36 ladder slots per page.

The category tab item templates are `GUIS.KIT-EDITOR.LADDER-SELECTOR.ICONS.CATEGORY` and `...ICONS.SELECTED-CATEGORY`; they support `%category%` and `%ladders%` (the number of ladders in that category). The selector title at `...LADDER-SELECTOR.TITLE` can also use `%category%`. The `CATEGORIES` section is protected during automatic `guis.yml` updates, so your added categories and values are retained.
## Cosmetic presets

`cosmetic-presets.yml` defines pre-made designs players pick in `/cosmetics` (Presets button in the armor trim and shield menus). A selected preset overrides the player's own design until they pick "Use My Own Design" or edit their own design.

- `ARMOR-TRIMS.<id>`: `NAME`, `ICON`, `PATTERN` and `MATERIAL` (trim ids such as `eye` and `gold`) for every piece, with optional `HELMET`/`CHESTPLATE`/`LEGGINGS`/`BOOTS` overrides that take their own `PATTERN` and `MATERIAL`.
- `SHIELDS.<id>`: `NAME`, `BASE-COLOR` and `LAYERS` as `COLOR:pattern` (bottom to top, max 6).

Each preset needs `zpp.cosmetics.preset.trim.<id>` or `zpp.cosmetics.preset.shield.<id>`. The file is never overwritten by updates; delete it to get the bundled presets back. Manual changes apply after a restart.

Admins with `zpp.practice.preset` can add presets in-game with `/practice preset add`, which applies immediately. Rename the item in your hand with `/practice rename <name>` first; that name becomes the preset `NAME` and its plain text the preset id. Holding a shield with a base color or patterns (max 6) saves a shield preset. Otherwise the trims of your worn armor are saved (each piece keeps its own trim; pieces without one use the first piece's trim), or, if you wear no trimmed armor, the trim of the held armor piece for all four pieces; the held item becomes the preset icon. An existing id is never overwritten.
