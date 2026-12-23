---
description: Detailed arena creation and setup workflow.
---

# Arena Setup

Set up and enable your ladders first. Arena ladder assignment only adds ENABLED ladders.

## Arena types

- **BASIC**: normal arena, no building.
- **BUILD**: normal arena, building allowed.
- **FFA**: free-for-all arena.

A normal (BASIC/BUILD) arena only accepts ladder types with the same build flag.

XP bottles and wind charges work in non-build matches, including several matches sharing the same arena. Bottles, orbs and charges are hidden from other matches; only the throwing match can collect the XP, and a wind burst only pushes that match's fighters, never triggers arena blocks and is only shown to that match and its spectators. Leftover orbs are removed when the arena resets.

Beds and portals are not arena types. They are set up by the ladder types you assign:

- BEDWARS, FIREBALL_FIGHT or MLG_RUSH: both bed locations are required.
- BRIDGES or BATTLE_RUSH: both portals are required.
- GHAST_PVP: no beds or portals. Build the arena over the void. Keep about 4x4x5 blocks of empty air directly under each team spawn: the happy ghast floats there and a temporary glass block under the spawn holds the players until the countdown ends.

FFA arenas accept only BASIC ladders (non-build FFA) or BUILD ladders (build FFA) that use default knockback.

## Step 1: Create

Run:

- `/arena create <name>`

The name must be 4-16 characters, with no spaces or accents. The server allows up to 243 arenas.

Pick the arena type in the GUI.

<figure><img src="../.gitbook/assets/Screenshot 2024-10-10 at 22.01.02.png" alt="Arena type selector"><figcaption><p>Arena type selector</p></figcaption></figure>

After you pick a type, the arena setup GUI opens. You also receive the setup wand.

<figure><img src="../.gitbook/assets/Screenshot 2024-10-10 at 22.09.25.png" alt="Build arena setup GUI"><figcaption><p>Build arena setup</p></figcaption></figure>

<figure><img src="../.gitbook/assets/Screenshot 2024-10-10 at 22.14.17.png" alt="FFA arena setup GUI"><figcaption><p>FFA arena setup</p></figcaption></figure>

## Step 2: Set the icon

1. Hold an item that has a display name. Rename it first with `/practice rename <name>`. The command refuses items without a name.
2. Run `/arena set icon <arena>`.

The arena must be disabled, unless `SETUP.ALLOW-ICON-EDIT-WHILE-ENABLED: true` in config.yml.

If `ARENA.DEFAULT-ICON.ENABLED: true`, an icon is not required.

## Step 3: Build or paste the map

Use your build tool (FAWE recommended) to build or paste the map in any world except the lobby world and arena copy worlds. The empty `arenas` world is made for this.

Use a world dedicated to arenas. A world that holds an arena cannot hold the lobby, and it cannot be unloaded while the server runs. For a Nether or End atmosphere, create a Nether or End world with your world manager (for example `/mv create arenas_nether nether -t flat`) and build there. Vanilla rules still apply: water evaporates in the Nether.

## Step 4: Use the setup wand

Run:

- `/arena setup <arena>`

You can also right-click slot 10 in the arena main GUI.

Wand controls:

- Shift + Left-click: next mode.
- Shift + Right-click: previous mode.
- Drop (Q): exit the wand.

Mode order for normal arenas:

Spawn Points → Party FFA Spawns → Dead Zone → Spectator Position → Gates → (build only: Build Height Limit → Bed Locations → Portal Setup) → Arena Status → Corners

Mode order for FFA arenas:

FFA Spawns → Safe Spot → Dead Zone → Spectator Position → (build only: Build Height Limit) → Arena Status → Corners

Mode details:

- **Corners**: left-click a block = corner 1, right-click = corner 2. Both must be in the same world, and that world can't be the lobby world or an arena copy world. The whole map must be inside the two corners.
  - Moving corners removes spawns, the spectator position, beds, portals, gates and the dead zone that end up outside the new region.

<div align="left"><figure><img src="../.gitbook/assets/68747470733a2f2f776f726c64656469742e656e67696e656875622e6f72672f656e2f6c61746573742f5f696d616765732f6375626f69642e706e67.webp" alt="Cuboid corner selection"><figcaption><p>Corner selection example</p></figcaption></figure></div>

- **Spawn Points**: left-click a block = position 1, right-click = position 2.
  - The spawn is placed on top of the block centre, facing snapped to 45°.
  - Spawns must be inside the region and at least 1 block apart.
- **Party FFA Spawns**: right-click a block to add a spawn (max 18). Left-click removes the last one. Right-click a marker to remove that one.
  - Party FFA players are spread across these points. Without any, spawn positions 1 and 2 are used.
  - Also available with `/arena set partyffaspawn <arena>`.
- **FFA Spawns** (FFA arenas): same controls as Party FFA Spawns, max 18.
- **Safe Spot** (FFA arenas): left-click a block = corner 1, right-click a block = corner 2, left-click air = clear. Blocks inside the 3D safe spot cannot be broken, placed, flooded, or blown up, and players inside are protected from PvP and damage.
- **Dead Zone**: right-click sets it at your current Y. Left-click removes it.
  - It must be below every spawn. Players at or below it die.
  - Without a dead zone, the region's lowest Y is used.
  - Not used in FFA arenas. FFA only kills players who leave the region.
- **Spectator Position**: right-click a block to set it (on top of the block centre, facing snapped to 45°). Left-click removes it.
  - Players who leave the region while dead or respawning, and spectators who leave the region or get stuck, are sent here.
  - It must be inside the region. Arena copies get it shifted with the copy.
  - Without it, the plugin uses the point just above the region centre, which can be inside blocks.
- **Build Height Limit** (build arenas): right-click sets it at your current Y. You must be inside the region. Left-click removes it.
  - Without a limit, no height limit is checked.
- **Bed Locations** (build arenas): left-click a bed block = bed 1, right-click = bed 2.
- **Portal Setup** (build arenas): left-click = portal 1, right-click = portal 2.
  - Each portal turns a 3x3 area at the clicked Y into end portal blocks.
  - It must be more than 1 block above the dead zone (or the region bottom).
  - The two portals cannot overlap.
- **Gates**: left-click a block = gate corner 1, right-click the opposite block = gate corner 2. See [Gates](#gates) for the full setup.
- **Arena Status**: right-click enables the arena. This also ends the setup session for everyone in this arena.

## Step 5: Assign ladder types and ladders

Open **Ladders** from the arena main GUI (slot 15).

<div data-full-width="true"><figure><img src="../.gitbook/assets/Screenshot 2023-09-24 at 11.07.50.png" alt="Arena ladder type assignment" width="563"><figcaption><p>Assign ladder types</p></figcaption></figure></div>

<figure><img src="../.gitbook/assets/Screenshot 2023-09-24 at 11.16.11.png" alt="Arena ladder assignment list" width="563"><figcaption><p>Fine-tune ladder assignments</p></figcaption></figure>

- Toggling a ladder type auto-assigns every enabled ladder of that type.
- Remove single ladders you do not want in this arena.
- Removing ladder types or ladders needs the arena disabled.
- On an enabled arena, you cannot add a bed or portal ladder type unless the beds or portals are already set.
- The **Custom Kit** toggle (default on) decides whether custom-kit matches can use this arena. Turning it off needs the arena disabled.

## Step 6: Destroyable blocks (breakable map blocks)

**In build matches, players can only break blocks they placed.** To let players break specific map blocks (for example wool, wood or end stone), add those blocks to the ladder.

1. Run `/setup ladder` and pick a build ladder.
2. Click **Destroyable Blocks** (end stone icon). The ladder must be disabled.
3. Add block items to the GUI: click them, use a number key, or shift-click. Non-block items are rejected.
4. To remove a block, take its item out of the GUI.
5. The list saves when you close the GUI.

Details:

- The list is stored in `ladders/<ladder>.yml` under `destroyable-blocks`. Matching is by material.
- Broken map blocks drop items and are restored after the match.
- The arena's build height limit and side build limit still apply.
- Explosions (TNT, fireballs, creepers) also break listed blocks.
- You do not need this list if the ladder's "Break All Blocks" setting is on.
- In FFA, destroyable blocks of the player's current FFA ladder work when `FFA.ALLOW-DESTROYABLE-BLOCK: true` (config.yml). Only the build height limit is checked there.

## Step 7: Optional settings

### Side build limit

**Command:** `/arena set sidebuildlimit <arena> <0-10>`

- Build arenas only. The arena must be disabled.
- Shrinks the build and break area by this many blocks on each side (north, south, east, west).
- `0` = off.

### Portal protection

**Command:** `/arena set portalprot <arena> <radius>`

- Build arenas only. The arena must be disabled.
- Radius: 0-20 blocks from the portal centre.
- Protects a sphere around each portal from:
  - Block placing and breaking
  - Bucket use (lava/water)
  - Liquid flow into the area
- Only used by BRIDGES and BATTLE_RUSH.
- Radius `0` or `1` = off.

### Gates

Gates are cages or walls around the spawns. They hold the players during the start countdown and open with an animation when the round starts.

**Set up a gate:**

1. Set the spawn points first (Spawn Points / Party FFA Spawns mode).
2. Build the gate around a spawn point in the map. Use any blocks (glass, iron bars, wool, ...). Keep the spawn point free and do not make the floor under it part of the gate.
3. Run `/arena setup <arena>` and Shift + click with the wand until the mode is **Gates**.
4. Left-click one corner block of the gate.
5. Right-click the opposite corner block. The gate and its blocks are saved, and a `Gate #1` label appears above it.
6. Repeat for every spawn. A duel arena usually needs 2 gates.
7. Pick the animation with the **Gates** item in the arena settings (arena main GUI → **Settings**; left-click = next, right-click = previous).

> **Build and non-build arenas work differently. The plugin handles both for you:**
>
> - **Build arenas:** the gate blocks stay in the map. The plugin removes them when the fight starts and puts them back every round and after the match.
> - **Non-build arenas:** several matches share the arena, so the plugin removes the gate blocks from the map as soon as you mark the gate. Each match is then shown its own gate during its own countdown only. If blocks are built inside a gate later, the next match removes them and warns in the console.

**Animations:**

| Animation | What happens |
| --- | --- |
| `INSTANT` | The gate disappears at once, with block particles. |
| `SINK` | The blocks slide down into the floor. |
| `RISE` | The blocks rise up like an elevator and shrink away. |
| `SHRINK` | Every block shrinks into its own centre. |
| `DOORS` | The gate splits in the middle and both halves slide to the sides. |
| `SHATTER` | The blocks fly outward and spin, with block particles. |
| `WAVE` | The gate disappears row by row, from the top down. |
| `RANDOM` | A random animation from the list above, every round. |

Arenas without their own animation use `ARENA.GATES.DEFAULT-ANIMATION` from config.yml. Animation length, particles and sound are also set in config.yml (see [Configuration files](../informations/configuration/matches-and-arenas.md#arena-gates)).

**Edit or remove a gate:**

- In Gates mode, look at a gate and right-click to remove it. This also works in non-build arenas, where the gate has no blocks in the map.
- Left-click the air to remove the last gate.
- In non-build arenas, removing a gate puts its blocks back into the map, so you can change the design and mark it again.
- Changed the design of a gate? Remove it and mark it again. Otherwise the old blocks are used.

**Rules and limits:**

- Gates cannot overlap.
- A gate cannot contain a spawn point or the block under it.
- One gate can hold at most `ARENA.GATES.MAX-BLOCKS` blocks (default 256), in a box of at most 4096 blocks.
- Moving the arena corners removes the gates that end up outside the new region.
- Mark the gates before you create arena copies, because an arena with copies cannot be edited. Copies use the gates of the main arena.
- The ladder's **Start Move** setting still decides if players can walk inside the cage during the countdown.
- Rounds without a start countdown open the gates right away.

### Static border

Arena main GUI → **Settings** → **Static Border** (iron bars): toggle a world border around the arena for duel, party, bot, and FFA arenas.

- The border is square. Its size is the longer side of the arena region, centered on the region.
- It shows from the start of the live round and never shrinks. Players cannot walk or ride a boat, horse or minecart through it, liquids do not flow out through it, and ender pearls cannot land outside the arena.
- It works with every ladder type, also bed ladders.
- If the ladder also has a [shrinking border](ladder-setup.md#shrinking-border), the static border shows first, then the shrinking border takes over when it starts.
- Arena copies use the setting of the main arena.

### Time and weather

Arena main GUI → **Settings** → **Time** (clock) and **Weather** (water bucket); FFA arenas have them in their **Settings** too. They can be changed while the arena is enabled. Left-click goes to the next option, right-click to the previous one.

- Time: `DEFAULT`, `SUNRISE`, `DAY`, `SUNSET`, `NIGHT`. `DEFAULT` keeps each player's own world time setting.
- Weather: `DEFAULT`, `CLEAR`, `RAIN`. `DEFAULT` keeps the world's weather.
- Fighters and spectators see the arena's time and weather. Back in the lobby they get their own setting again.
- Both are only visual. Riptide tridents and lightning rods need real rain or thunder: put the arena in its own world and set the weather there with `/weather`, and turn off the weather cycle with `/gamerule doWeatherCycle false`.
- Arena copies use the setting of the main arena.

### Locator bar

Arena main GUI → **Settings** → **Locator Bar** (compass); FFA arenas have it in their **Settings** too. It is off by default. It can be changed while the arena is enabled.

- Off: the locator bar is hidden during matches.
- On: the locator bar shows only the players of the same match, or the same FFA arena. Players outside the match are never shown.
- Arena copies use the setting of the main arena.

### FFA arena settings

Open the arena main GUI, then **Settings**. The arena must be disabled.

- Build
- Map Blowable (explosions break arena blocks; TNT works whenever Build is on)
- Re-kit After Kill
- Lobby After Death
- Health Below Name
- Health Reset On Kill
- Allow Drop Items
- Allow Pickup Items
- Protect Arena Blocks (players break only player-placed blocks, even when the ladder has Break All Blocks or destroyable blocks; off by default)
- Static Border (square world border around the FFA arena; off by default)

Defaults come from `FFA.HEALTH-RESET-ON-KILL`, `FFA.HEALTH-BELOW-NAME`, `FFA.ALLOW-DROP-ITEMS` and `FFA.ALLOW-PICKUP-ITEMS`.

Slot 31 opens or closes the FFA.

### Other settings

- Arena chunks are not kept loaded. They load when a match starts in the arena and unload after its reset. The old `ARENA.LOAD-CHUNKS` option was removed.

### Making arena copying faster

Fast copy is on by default (`ARENA.FAST-COPY.ENABLED: true`). It uses more server resources but copies much faster.

If you have FastAsyncWorldEdit (FAWE) installed, set `ARENA.FAST-COPY.USE-FAWE: true`. It is `false` by default.

```yaml
ARENA:
  FAST-COPY:
    USE-FAWE: false     # requires FAWE plugin, set to true if installed
    ENABLED: true       # enables fast copy mode
    MULTIPLIER: 10      # speed multiplier (higher = faster but more lag)
```

Start with `MULTIPLIER: 10` and increase it carefully if your server can handle it.

## Step 8: Enable and test

Requirements to enable:

- **Normal arenas**:
  - Icon (not needed with the default icon enabled)
  - Region corners
  - Both spawn positions
  - Beds or portals, if an assigned ladder type needs them
- **FFA arenas**:
  - Icon (not needed with the default icon enabled)
  - Region corners
  - At least 1 FFA spawn
  - At least 1 ladder

Enable the arena with one of:

- `/arena enable <arena>`
- The arena main GUI (slot 11)
- The wand's Arena Status mode

On reload, an enabled arena with no ladder types is disabled automatically.

Then run test matches.

## Build arena copies

Build arenas use async copy generation. Copies are saved in `<world>_copy`, a void world created next to the arena's world (copies of arenas in `arenas` go to `arenas_copy`). If a world with that name already exists and wasn't created by ZonePractice, copy generation is refused. The copy world uses the same dimension as the arena's world (Overworld, Nether or End), so the sky and fog match.

Open the arena main GUI, then **Copies** (slot 14).

<figure><img src="../.gitbook/assets/ezgif.com-reverse.gif" alt="Arena asynchronous copy creation"><figcaption><p>Asynchronous arena copy creation</p></figcaption></figure>

- Generating copies needs the arena ENABLED. The maximum is 64 copies.
- Deleting the last copy needs the arena disabled.
- `ARENA.TELEPORT-TO-COPY` (default `false`) teleports you to the copy being made, so you can watch it.
- While copies exist, you cannot edit corners, spawns, beds, portals, limits or Party FFA spawns. Delete the copies first.
- You cannot disable an arena while a copy is generating.

### Copy mode

Each copy runs in **Build** mode (the default) or **Basic** mode. Right-click a copy in the **Copies** GUI to switch it. You can't switch a copy while a match, bot match or addon lease is using it.

- Build ladders play on the main arena and its build-mode copies.
- Basic ladders play only on basic-mode copies. To let a basic ladder use this map, assign its basic ladder type and ladder to the build arena in the ladder type GUI, then switch one copy to Basic.
- Only one copy per arena can be in Basic mode. It hosts several basic matches at once, like a basic arena.
- The mode is saved per copy in the arena file (`copies.<copy>.basic`).

## GUI shortcuts

- `/setup arena` opens the arena list. Left-click = settings, right-click = teleport.
- Arena main GUI:
  - Slot 10: left-click = info, right-click = setup wand
  - Slot 11: enable/disable
  - Slot 12: settings (static border, gates, time, weather, locator bar)
  - Slot 14: copies (build arenas) or settings (FFA arenas)
  - Slot 15: ladders
  - Slot 16: location info
  - Slot 34: freeze
  - Slot 35: delete (arena must be disabled)

## Management commands

- `/arena info <arena>`, `/arena teleport <arena>`, `/arena enable <arena>`, `/arena disable <arena>`, `/arena delete <arena>` (`zpp.setup`)
- `/arena freeze <arena>` (`zpp.arena.freeze`): enabled non-FFA arenas only. Toggles on and off.
- `/arena stop <arena>` (`zpp.arena.stop`): ends live matches in the arena.

Disabling an arena is refused while matches are running.

## Troubleshooting

If the setup wand does not appear:

- Confirm the arena is disabled
- Confirm you have `zpp.setup`
- Re-run `/arena setup <arena>`

If the arena cannot be enabled:

- Re-check the required points for this arena type
- Re-check ladder assignment
- Confirm the region corners are valid

If a ladder is missing from the arena:

- The ladder must be enabled before you toggle its type.

If location edits are refused:

- Delete the arena copies first.

If a gate is refused when you mark it:

- Set the spawn points first and keep them and the floor under them out of the gate box.

If a gate is not shown or is outdated:

- Remove the gate and mark it again after you change its blocks, and make sure the arena has no copies while you edit it.
