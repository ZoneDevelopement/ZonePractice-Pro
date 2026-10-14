---
description: Detailed ladder creation and setup workflow.
---

# Ladder Setup

This guide is written as a safe step-by-step flow for first-time admins.

## Before you begin

Make sure:

- You can run `/setup`
- You already set lobby with `/practice lobby set`

## Default ladders created automatically

These are generated in `plugins/ZonePracticePro/ladders/`:

`archer`, `axe`, `battlerush`, `bedwars`, `boxing`, `bridges`, `builduhc`, `cart`, `crystal`, `diamondpotion`, `fireball`, `gapple`, `mace`, `mlgrush`, `netheritepotion`, `pearlfight`, `sg`, `skywars`, `soup`, `spearelytra`, `spearmace`, `spleef`, `sumo`, `sword`, `tntsumo`.

You can edit these or create new ladders.

## Step 1: Create a ladder

Run:

- `/ladder create <name>`

A ladder type selector GUI opens.

<figure><img src="../.gitbook/assets/ezgif.com-reverse-2.gif" alt="Ladder type selector"><figcaption><p>Ladder type selector</p></figcaption></figure>

## Step 2: Choose a ladder type

Available types include:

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

After choosing type, the ladder setup GUI opens.

<figure><img src="../.gitbook/assets/ezgif.com-reverse-5.gif" alt="Ladder setup main GUI"><figcaption><p>Ladder setup GUI</p></figcaption></figure>

## Step 3: Set icon and display name

1. Hold the item you want as icon.
2. (Optional) Rename it with `/practice rename <name>`.
3. Run `/ladder set icon <ladder>`.

Tip: the item display name becomes the ladder display name in menus.

## Step 4: Set inventory and effects

Set inventory:

- `/ladder set inventory <ladder>`

Set effects:

- `/ladder set effect <ladder>`

Then adjust ladder settings in GUI.

<figure><img src="../.gitbook/assets/ezgif.com-reverse-6.gif" alt="Ladder settings GUI"><figcaption><p>Ladder settings</p></figcaption></figure>

## Step 5: Assign match types and final settings

In ladder settings GUI:

- Enable at least one match type
- Configure ranked/unranked behavior
- Configure type-specific options (for example SkyWars loot, Boxing hit goal)

### Settings menu layout

The ladder Settings menu groups related options into sub-menus, and each group icon lists the settings it contains.

| Group | What it contains |
| --- | --- |
| Cooldowns | Ender pearl, golden apple, wind charge, fireball and firework rocket cooldowns |
| Rounds & Timing | Rounds, start countdown, multi round start countdown, start moving, round end delay, max duration, countdown titles, round status titles |
| Health & Combat | Hearts, regeneration, hunger, attack cooldown, knockback, health below name, pull players with rod |
| Building & Explosives | TNT fuse time, TNT auto ignite, break all blocks, block/temporary block return delay, reset build after round, fireball block destroy, creeper explosion delay |

A group only appears when the ladder type has at least two of its settings; otherwise the setting is shown on the main Settings page, together with kit editing, drop inventory, weight class, Shrinking Border and type-specific options such as Boxing hits or SkyWars loot.

### Per-ladder configurable settings

- **Hearts / Max Health** — custom health per ladder (`ladder max health`)
- **Match types** — select which match types are available (Duel, Party FFA, etc.)
- **Ender pearl cooldown** — override the global cooldown per ladder
- **Wind charge cooldown** — override per ladder
- **Golden apple cooldown** — override per ladder
- **Firework rocket cooldown** — override per ladder (Settings → Cooldowns)
- **Ranked/unranked** — enable or disable per weight class
- **Build limit** — override default arena build limit
- **TNT auto ignite / fuse time** — placed TNT is lit immediately when TNT Auto Ignite is on, for every build ladder including BedWars and Fireball Fight (on by default for new BedWars and Fireball Fight ladders; existing ladders keep their saved setting). With it off, players light TNT themselves.
- **Shrinking border** — Settings → Shrinking Border: toggle it and set start delay, shrink time, final size, damage and damage interval (see [Configuration Files](../informations/configuration-files.md#shrinking-border))

The shrinking border is available for BASIC, BUILD, SKYWARS, BRIDGES, BATTLE_RUSH and CREEPER ladders. It is not available for bed ladders (BedWars, Fireball Fight, MLG Rush), where a bed could end up outside the border.

In bed ladders, explosions never break the two team beds set on the arena; any other bed in the map follows the normal block rules.

Ladder type-specific options:

| Type | Extra options |
| --- | --- |
| BOXING | Custom attack cooldown, hit goal |
| SKYWARS | Chest loot configuration |
| BEDWARS | Bed break mechanics |
| BRIDGES | Regenerating arrow settings |
| AXE | Shield stun mechanics |
| TNT_SUMO | Explosion physics (radius, multipliers, falloff) |
| FIREBALL_FIGHT | Fireball speed, yield, explosion knockback |

## Step 6: Enable and test

Before enabling, verify:

- Icon is set
- Inventory is set
- Match type is set
- Type-specific required options are complete

Then run test fights.

## Management commands

- `/ladder info <ladder>`
- `/ladder freeze <ladder>`
- `/ladder stop <ladder>`
- `/ladder delete <ladder>`

## Important safety notes

- Edit ladders while disabled whenever possible.
- If players are currently fighting, use `/ladder stop <ladder>` before major edits.

## Troubleshooting

If `/ladder set icon` fails:

- Hold a real item (not air)
- Make sure it has a display name

If inventory does not save:

- Confirm ladder is not enabled
- Re-run `/ladder set inventory <ladder>` and save properly
