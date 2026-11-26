---
description: Generated files, updates, reloads, and data storage.
---

# File Management

Use this page to understand the files ZonePractice creates, how updates preserve your settings, and where player data is stored.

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

`UPDATE-CHECKER.ENABLED` in `config.yml` defaults to `true` and is the master switch. At startup, the plugin asynchronously checks Modrinth for stable releases, excluding beta and alpha builds. `UPDATE-CHECKER.INCLUDE-DEV-BUILDS` also defaults to `true`; set it to `false` to disable beta dev build checks while keeping stable release checks enabled. Alpha and other beta builds remain excluded. Dev builds from the same base release count as newer according to their build number. Restart the server after changing either setting. The checker notifies the console and joining players with `zpp.update.notify` permission and links to the Modrinth versions page.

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
