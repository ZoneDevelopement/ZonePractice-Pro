---
description: Detailed ladder creation and setup workflow.
---

# Ladder Setup

This guide is written as a safe step-by-step flow for first-time admins.

## Before you begin

Make sure:

- You can run `/setup`
- You already set lobby with `/practice lobby set`

## Default ladders

When the plugin starts, the bundled ladder files are copied to `plugins/ZonePracticePro/ladders/`, but only if that folder does not exist yet.

The bundled ladders are:

`archer`, `axe`, `battlerush`, `bedwars`, `boxing`, `bridges`, `builduhc`, `cart`, `creeper`, `crystal`, `diamondpotion`, `fireball`, `gapple`, `mace`, `mlgrush`, `netheritepotion`, `pearlfight`, `sg`, `skywars`, `soup`, `spearelytra`, `spearmace`, `spleef`, `sumo`, `sword`, `tntsumo`.

You can edit these or create new ladders.

## Step 1: Create a ladder

Run:

- `/ladder create <name>`

The name must be 2-20 characters, with no spaces and no accents. Names are unique and not case-sensitive. Only players can run this command.

If `SETUP.MAX-LADDERS` in config.yml is above 0, it limits the total number of ladders. `0` or `-1` means unlimited.

A ladder type selector GUI opens. Picking a type creates the ladder and opens its setup GUI.

<figure><img src="../.gitbook/assets/ezgif.com-reverse-2.gif" alt="Ladder type selector"><figcaption><p>Ladder type selector</p></figcaption></figure>

To find an existing ladder later, run `/setup ladder`. It opens the ladder list. Click a ladder to open its main GUI. `/setup` opens the setup hub.

## Step 2: Choose a ladder type

Available types:

- `BASIC`
- `BUILD`
- `SUMO`
- `TNT_SUMO`
- `BOXING`
- `PEARL_FIGHT`
- `SPLEEF`
- `SKYWARS`
- `BEDWARS`
- `FIREBALL_FIGHT`
- `MLG_RUSH`
- `BRIDGES`
- `BATTLE_RUSH`
- `CREEPER` (build ladder with a Creeper Explosion Delay setting and the shrinking border)
- `PILLARS` (Pillars of Fortune: build ladder where players get random items on a timer. Duel and Party FFA only)
- `RANDOMIZER` (Randomizer: each player gets a random kit from a pool of Basic and Build ladders; this ladder's settings run the match)
- `GHAST_PVP` (Ghast PvP: each team stands on its own happy ghast over the void. No respawns: kill the enemies, or kill their ghast so they fall. Players can heal their own ghast with healing arrows. Each ghast wears a harness in its team color; right-click your own ghast to ride and steer it (up to 4 riders). A ridden ghast cannot fly out of the arena or past the shrinking border. Needs no beds, but see [Arena Setup](arena-setup.md))

<figure><img src="../.gitbook/assets/ezgif.com-reverse-5.gif" alt="Ladder setup main GUI"><figcaption><p>Ladder setup GUI</p></figcaption></figure>

## Step 3: Set icon and display name

1. Hold the item you want as icon. It must have a display name and cannot be air.
2. (Optional) Rename it with `/practice rename <name>`.
3. Run `/ladder set icon <ladder>`.

Tip: the item display name becomes the ladder display name in menus.

The icon can only be changed while the ladder is disabled, unless `SETUP.ALLOW-ICON-EDIT-WHILE-ENABLED: true` in config.yml.

## Step 4: Set inventory and effects

Set the inventory:

- `/ladder set inventory <ladder>` saves your current inventory as the kit.

Set the effects:

- Click the effects icon (potion) in the ladder's inventory GUI. It lists every effect. Left-click adds an effect or raises its level, right-click lowers it and removes it at level 1, and shift-left/shift-right change its duration by 30 seconds. A new effect lasts the whole match until you give it a duration.
- `/ladder set effect <ladder>` still saves your active potion effects.

Both need the ladder to be disabled.

<figure><img src="../.gitbook/assets/ezgif.com-reverse-6.gif" alt="Ladder settings GUI"><figcaption><p>Ladder settings</p></figcaption></figure>

## Ender chest

- Set it in the ladder's Inventory setup GUI with the Ender Chest button. The ladder must be disabled.
- In a match, players open it by right-clicking an ender chest in the arena. Each player gets their own copy, and their real ender chest is never touched.
- If the ladder has no ender chest, ender chests behave normally.
- Players can arrange their own ender chest layout in the kit editor (the Ender Chest Layout button shows when the ladder has an ender chest). A saved layout that no longer matches the ladder's items (different items or amounts) falls back to the ladder's default.

## Step 5: Match types and weight class

Open the ladder main GUI and click **Match Types** (slot 16). Click a match type to turn it on or off.

- Match types: `DUEL`, `PARTY_FFA`, `PARTY_SPLIT`, `PARTY_VS_PARTY`, and `BOT` (Bot Practice) on BASIC and BUILD ladders while the bot addon is available. See [Bot Practice](bot-practice.md).
- `PARTY_FFA` is not offered for `BEDWARS`, `FIREBALL_FIGHT`, `MLG_RUSH`, `BRIDGES`, `BATTLE_RUSH` and `GHAST_PVP`.
- Match types can only be changed while the ladder is disabled.

The **Weight Class Selector** is in the Settings GUI. Each click moves to the next value: Unranked, Ranked, Unranked & Ranked.

- Switching to Ranked resets the match types to `DUEL` only, plus `BOT` if it was on.
- A ranked-only ladder's match types cannot be edited.

## Step 6: Settings

Open the ladder main GUI and click **Settings** (slot 15). Left-click lowers a number and right-click raises it. Which settings appear depends on the ladder type.

### Settings menu layout

Open `/setup`, choose **Ladders**, select a ladder, then click **Settings** in the ladder's main GUI. The Settings page groups related options into automatically generated category buttons. Each category icon lists the settings it contains. Click a category to open its settings submenu. A submenu appears only when that ladder type supports at least two settings in the category; when it supports zero or one, any supported setting stays on the main Settings page.

| Group | What it contains |
| --- | --- |
| Cooldowns | Ender pearl, golden apple, wind charge, fireball and firework rocket cooldowns |
| Rounds & Timing | Rounds, start countdown, multi round start countdown, start moving, round end delay, max duration, countdown titles, round status titles |
| Health & Combat | Hearts, regeneration, hunger, attack cooldown, knockback, health below name, pull players with rod, legacy pearl velocity, legacy blast protection |
| Building & Explosives | TNT fuse time, TNT auto ignite, break all blocks, crafting, block/temporary block return delay, reset build after round, fireball block destroy, creeper explosion delay |
| Pillars | Item interval, items per drop, Everything Mode, Pillars item pool and fall damage |

The category names, titles, and icons can be customized in `guis.yml`. Set category title text under `GUIS.SETUP.LADDER.SETTINGS.CATEGORY-TITLES`; the available keys are `COOLDOWNS`, `ROUNDS-TIMING`, `HEALTH-COMBAT`, `BUILDING`, and `PILLARS`. Set each category button's icon under `GUIS.SETUP.LADDER.SETTINGS.ICONS.CATEGORY.<KEY>` using the corresponding key. These are built-in categories chosen automatically from the ladder's supported settings; server owners do not create categories by adding settings or category entries.

Click **Go Back** in a category submenu to return to the ladder's main Settings page. Click **Go Back** there to return to the ladder main GUI. Settings that do not have a category submenu, including Editable, drop inventory, weight class, Shrinking Border and type-specific options, remain on the main Settings page.

### Common settings

| Setting | Range (default) |
| --- | --- |
| Rounds | 1-10 (1) |
| Hearts | 1-20 (10) |
| Start countdown | 2-5 s (3) |
| Max duration | 60-6000 s, steps of 30 (600) |
| Round end delay | 0-30 s (3) |
| TNT fuse time | 1-10 s (4) |
| Ender pearl cooldown | 0-60 s, steps of 0.5 (config.yml value, 13 s) |
| Golden apple cooldown | 0-30 s, steps of 0.5 (config.yml value, 0 s) |
| Wind charge cooldown | 0-30 s, steps of 0.5 (config.yml value, 0.5 s) |
| Firework rocket cooldown | 0-30 s, steps of 0.5 (config.yml value, 1 s) |
| Hit delay (attack cooldown) | 0.0-3.0, steps of 0.1 (1.0) |
| Pull players with rod | On/off (on) |
| Item pickup (pick up items from the ground) | On/off (on) |
| Legacy pearl velocity (pearl landing stops momentum, pre-1.21.2 style) | On/off (off) |
| Legacy blast protection (only the highest Blast Protection piece reduces explosion knockback) | On/off (off) |
| Multi-round start countdown | On/off (on) |
| Start moving | On/off (on) |
| Regeneration, hunger | On/off (on) |
| Drop inventory in party games | On/off (off) |
| Health below name | On/off (off) |

Legacy options are available on every ladder type and also apply to FFA arenas using that ladder; events are not affected.

**Elytra start delay** (0-30 s, 0 is off) is set in the ladder's Inventory GUI, not in Settings. Shift+click an elytra in the kit, in any slot: Shift+left takes off 1 s, Shift+right adds 1 s. The ladder must be disabled to change it. The delay is per ladder, so all elytras share it. Elytras stay broken that many seconds after the round goes live, so nobody takes off at once, then get their original durability back. It applies every round, not in FFA. The config key is `settings.elytrastartdelay`.

**Max Duration** ends the match after that many seconds. Lower it below 60 seconds to set it to **Unlimited**; the match then has no time limit.

Cooldown defaults come from `MATCH-SETTINGS.COOLDOWN` in config.yml when the ladder is created.

**Knockback Modifier** cycles through `DEFAULT` (vanilla), `NORMAL` and `COMBO`. The values for `NORMAL` and `COMBO` are in config.yml under `KNOCKBACK.NORMAL` and `KNOCKBACK.COMBO`. Restart the server after changing them.

**Hit delay** is the attack cooldown multiplier. `1.0` is vanilla. `0` removes the attack cooldown.

### Type-specific settings

| Type | Setting in the ladder Settings GUI |
| --- | --- |
| BOXING | Boxing Strokes to Win: 40-600 (step 20) |
| FIREBALL_FIGHT | Fireball Cooldown: 0.5-15 s. Fireball Block Destroy: on/off |
| SPLEEF | Snowball Mode: on/off |
| BATTLE_RUSH | Reset On Void Death: on/off (default off). When a player dies to the void, every other living player is sent back to their spawn right away. |
| CREEPER | Creeper Explosion Delay: 0.5-10 s |
| BEDWARS, FIREBALL_FIGHT, MLG_RUSH, BRIDGES, BATTLE_RUSH | Respawn Time: 0-10 s |
| MLG_RUSH | Block Return Delay |
| TNT_SUMO, PEARL_FIGHT, BATTLE_RUSH | Temporary Block Return Delay: -1 to 30 s (-1 = off) |
| SKYWARS | Chest loot GUI. Chest Loot Mode: Drop on Ground / Fill Chest |
| PILLARS | Item Interval: 1-60 s. Items Per Drop: 1-10. Everything Mode: on/off. Item pool GUI. Fall Damage: on/off. Start Moving: on/off |

Some options apply to every ladder of a type. They are set in config.yml:

- `MATCH-SETTINGS.LADDER-SETTINGS.BRIDGE.REGENERATING-ARROW`: BRIDGES regenerating arrow.
- `MATCH-SETTINGS.TNT-SUMO`: TNT fuse, a debug log, and explosion knockback (radius, strength, your own/enemy/teammate multipliers, and whether blocks shield players). Defaults follow vanilla TNT; they are not measured against other servers.
- `MATCH-SETTINGS.FIREBALL-FIGHT`: fireball speed, yield and explosion knockback.
- `MATCH-SETTINGS.BEDWARS.TNT-JUMP`: Bedwars TNT jump knockback, and damage from your own and other players' TNT.
- `MATCH-SETTINGS.GHAST-PVP`: Ghast PvP ghast `HEALTH` (default 100, which is 50 hearts).
- `MATCH-SETTINGS.BOXING`: custom attack cooldown for Boxing.

**Chest Loot Mode** (SkyWars, Drop on Ground by default) decides what happens when a player opens a chest. The SkyWars loot GUI has 5 pages of 45 slots. Each opened chest gets 4 to 9 random items from the loot you put there. Drop on Ground drops random loot from the SkyWars loot GUI and removes the chest. Fill Chest scatters that loot into the chest the first time it is opened in the match, so players take only what they need; the chest is restored at the end of the match.

### TNT auto-ignite

- Off by default for new ladders, except Fireball Fight ladders.
- Only shown for build ladders.
- When on, placed TNT is lit right away, but only while the round is live. The fuse uses the TNT fuse time setting.
- The bundled `bedwars`, `fireball` and `creeper` ladders have it on.
- Existing ladders keep their saved setting.

### Shrinking border

Settings → Shrinking Border: toggle it and set the start delay, shrink time, final size, damage and damage interval. See [Configuration Files](../informations/configuration/matches-and-arenas.md#shrinking-border).

It is available for `BASIC`, `BUILD`, `SKYWARS`, `BRIDGES`, `BATTLE_RUSH` and `CREEPER` ladders. It is not available for bed ladders (BedWars, Fireball Fight, MLG Rush), where a bed could end up outside the border.

In bed ladders, explosions never break the two team beds set on the arena. Other beds in the map follow the normal block rules.

- **Bed Explode** (Health & Combat, build ladders): right-clicking beds explodes them in the overworld (modern Bed PvP). Team beds in bed ladders are never exploded.
- **Crafting** (Building & Explosives, build ladders except TNT Sumo, Spleef and MLG Rush): lets players craft during a live round. On by default for `BUILD`, `SKYWARS` and `PILLARS`, off for every other type.
- **Wind Charge Reset** (Health & Combat, ladders with item cooldowns): throwing a wind charge beneath yourself while falling resets downward momentum before applying the upward blast. Disabled while wearing an Elytra.

## Step 7: Destroyable blocks

Destroyable blocks let players break specific map blocks, such as wool or end stone. This is only for build ladders.

1. Open the ladder main GUI and click **Destroyable Blocks** (slot 13). The ladder must be disabled.
2. Put block items into the GUI.
3. To remove a block, take its item out of the GUI.
4. The list saves when you close the GUI.

Blocks are matched by material. Broken map blocks drop items and are restored after the match. See [Step 6: Destroyable blocks](arena-setup.md#step-6-destroyable-blocks-breakable-map-blocks) in Arena Setup for details.

**Break All Blocks** is a separate setting. When on, players can break every map block. It is offered for `BUILD`, `PEARL_FIGHT`, `SKYWARS`, `BEDWARS`, `FIREBALL_FIGHT`, `BRIDGES`, `BATTLE_RUSH` and `CREEPER` only. You do not need the destroyable blocks list when it is on.

## Step 8: Custom kits (Editable)

- **Editable** (Settings): players can customize their kit for this ladder. Players can only edit it while the ladder is enabled, Editable is on and the ladder is not frozen.
- **Custom Kit Editor** (Inventory GUI, slot 47): defines extra items players may add in `/editor`. It only opens when Editable is on. If the weight class is Unranked & Ranked, it has separate ranked and unranked pages.
- Players need a group with `CUSTOM-KIT` of at least 1 in `groups.yml` to use `/editor`.

### Pillars of Fortune

Build the pillars into the arena map and set a spawn on top of each one: position 1 and 2 for duels, and the FFA positions for Party FFA. Assign the ladder to a build arena. Every Item Interval seconds of a live round, each alive player gets Items Per Drop random items. Items that do not fit in the inventory drop at the player's feet.

With **Everything Mode** on, players can get any item except the ones in `PILLARS.EVERYTHING.BLACKLIST` in config.yml. Potions and tipped arrows get a random effect and enchanted books a random enchantment. Blocks come in stacks of `PILLARS.EVERYTHING.BLOCK-AMOUNT`. The blacklist takes material names, and `*` matches any text (for example `*_SAPLING`). Spawn eggs, boats, minecarts and other items that create entities are blacklisted by default, because those entities are not removed when the match ends.

With Everything Mode off, players get items from the **Pillars Item Pool** GUI in the ladder settings. Put the items in it with the amounts and enchantments you want; each slot has the same chance.

**Fall Damage** (on by default) turns vanilla fall damage on or off. Falling into the arena's dead zone kills the player either way.

**Start Moving** (on by default, in the Rounds & Timing category) lets players move during the start countdown. Turn it off to freeze players on their pillars until the round starts.

Pillars ladders support the Duel and Party FFA match types only.

### Randomizer

Assign the Randomizer ladder to a build arena. Its own settings (hearts, regeneration, hunger, knockback, rounds, build settings and so on) run the match. A Randomizer ladder has no kit of its own, and its kit cannot be edited. Custom kits are not used.

Instead, open **Randomizer Kit Pool** in the ladder Settings GUI. It lists every Basic and Build ladder that has a kit, one page at a time. Each entry has a weight from 0 to 100:

- Left-click adds 1 weight, right-click removes 1.
- Hold Shift to change the weight by 10 instead.
- A weight of 0 means the ladder is not in the pool.

The item lore shows each ladder's chance: its weight divided by the total weight of the pool.

At the start of every round, each player rolls one ladder from the pool. They get that ladder's default kit and effects, and a chat message names the kit they got. Only the default kits are used.

With **Same Kit For Everyone** on (off by default), one ladder is rolled per round and every player gets the same kit.

If no ladder in the pool is valid when a round starts, players start with an empty inventory.

## Step 9: Enable and test

### Enable or disable

Click **Status** (slot 11) in the ladder main GUI to enable or disable the ladder.

To enable, the ladder needs:

- An icon
- Kit content (set the inventory first; not needed for Randomizer)
- SkyWars only: chest loot set in the SkyWars loot GUI
- Pillars only: Everything Mode on, or items in the Pillars item pool
- Randomizer only: at least one Basic or Build ladder with a kit in the kit pool

Match types are not required to enable a ladder. Queues only list ladders that have the `DUEL` match type. See below.

> **Warning: disabling a ladder**
>
> - Disabling is refused while matches with the ladder are running. Run `/ladder freeze <ladder>` first. This stops new matches from starting. Wait for the current matches to end, or end them with `/ladder stop <ladder>`. Then disable the ladder.
> - Disabling asks for confirmation.
> - The ladder is removed from every arena and from leaderboards. Its arena assignments are remembered until the server restarts. Enabling the ladder again restores them only if the server has not restarted.
> - All players' custom kits for this ladder are deleted, unless `SETUP.PRESERVE-CUSTOM-KITS-ON-LADDER-DISABLE: true` in config.yml.
> - The ladder's rows in the MySQL `ladder_stats` table are deleted.

### Locked while enabled

While a ladder is enabled, you cannot change:

- Settings (the Shrinking Border can be viewed but not changed)
- Inventory GUI
- Match types
- Destroyable blocks
- Custom kit editor items
- SkyWars loot
- Pillars item pool
- Randomizer kit pool

These commands are also blocked while enabled: `/ladder set inventory`, `/ladder set effect` and `/ladder delete`.

`/ladder set icon` is blocked too, unless `SETUP.ALLOW-ICON-EDIT-WHILE-ENABLED: true` in config.yml.

Disable the ladder first to make these changes.

### Show the ladder in queues (important)

The ranked and unranked queue selector GUIs only show ladders that are listed in config.yml:

- `QUEUE.UNRANKED.SELECTOR-GUI.CATEGORIES.<category>.LADDERS`
- `QUEUE.RANKED.SELECTOR-GUI.CATEGORIES.<category>.LADDERS`

A new ladder does not appear in queues until you add its name to one of these lists. Ladder names are not case-sensitive.

- Each category shows up to as many ladders as it has `LADDER-SLOTS` entries. A category uses its own `LADDER-SLOTS` list if it has one, otherwise the shared list under `SELECTOR-GUI`. The shared default list has 15 slots.
- A category also needs an entry in `SELECTOR-GUI.CATEGORY-SELECTOR-SLOTS`. Otherwise it is not shown.
- A ladder only shows if it has the `DUEL` match type.

### Arenas

A ladder can only be played on an enabled arena that has the ladder's type assigned.

- Build ladders need build arenas. Normal arenas only accept ladders with the same build setting.
- `BEDWARS`, `FIREBALL_FIGHT` and `MLG_RUSH` need both bed locations on the arena.
- `BRIDGES` and `BATTLE_RUSH` need both portals on the arena.

See [Arena Setup](arena-setup.md) for how to set up arenas.

### Test

After enabling, run test matches.

## Management commands

- `/ladder info <ladder>`: show the ladder's details.
- `/ladder freeze <ladder>`: stop new matches from starting on an enabled ladder. Run it again to unfreeze.
- `/ladder stop <ladder>`: end the live matches of an enabled ladder.
- `/ladder delete <ladder>`: delete a ladder. It must be disabled.

## Important safety notes

- Edit ladders while disabled whenever possible.
- If players are currently fighting, use `/ladder freeze <ladder>` and then `/ladder stop <ladder>` before major edits.

## Troubleshooting

If `/ladder set icon` fails:

- Hold a real item (not air)
- Make sure it has a display name
- Make sure the ladder is disabled, or `SETUP.ALLOW-ICON-EDIT-WHILE-ENABLED` is on

If inventory does not save:

- Confirm the ladder is not enabled
- Re-run `/ladder set inventory <ladder>`

If a ladder is not in the queue:

- The ladder must have the `DUEL` match type
- Its name must be in the queue category list in config.yml
- An enabled arena must have the ladder's type assigned

If you cannot edit a setting:

- Disable the ladder first
