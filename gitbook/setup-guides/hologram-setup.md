---
description: Hologram setup for global and ladder leaderboards.
---

# Hologram Setup

Holograms are created and managed with `/practice hologram`.

## Step 1: Create a hologram

Command:

- `/practice hologram create <name> <global|ladder_static|ladder_dynamic>`

Requirements and behaviour:

- You need `zpp.setup`.
- The lobby must be set, and you must be in the lobby world. You cannot be in a match, FFA, event or spectating.
- The name must be 9 characters or less and must be unique.
- The server allows up to 18 holograms.
- The hologram spawns at your location.
- The settings GUI opens right after.

Hologram type determines what data it shows:

- `global`: shows one global leaderboard (e.g. top ELO across all ladders).
- `ladder_static`: shows a single ladder's leaderboard (you pick which ladder).
- `ladder_dynamic`: cycles through ladders automatically, switching every few seconds.

## Step 2: Move and manage

Move an existing hologram to your location:

- `/practice hologram teleport <name>`: moves the hologram to you.

Manage holograms:

- `/setup hologram` lists your holograms. Left-click opens its settings. Right-click teleports you to it.

Then finish setup in the hologram GUI.

<figure><img src="../.gitbook/assets/ezgif.com-reverse-10.gif" alt="Hologram setup walkthrough"><figcaption><p>Hologram setup walkthrough</p></figcaption></figure>

## Step 3: Configure in the settings GUI

The settings GUI has these buttons:

- **Slot 10, leaderboard stat**: what data to rank players by. With ELO, unranked ladders are hidden.
- **Slot 12, ladder picker**: not used for `global`. For `ladder_static` you pick one ladder. For `ladder_dynamic` you pick several. Only enabled ladders are listed.
- **Slot 14, lines**: how many top positions to show, from 3 to 15. Default is 10. Left-click decreases, right-click increases.
- **Slot 16, enable/disable**.
- **Slot 35, delete**: asks for confirmation first.

All edits need the hologram to be disabled.

Requirements to enable:

- `global`: a stat.
- `ladder_static`: a ladder and a stat.
- `ladder_dynamic`: at least 1 ladder and a stat.

Available leaderboard stats:

| Stat | Ranks players by |
| --- | --- |
| ELO | Ranked elo rating |
| WIN | Total wins |
| KILLS | Total kills |
| DEATHS | Total deaths |
| WIN_STREAK | Current win streak |
| BEST_WIN_STREAK | Best ever win streak |
| LOSE_STREAK | Current lose streak |
| BEST_LOSE_STREAK | Best ever lose streak |

## Customizing the look in `config.yml`

Hologram visuals are set in `config.yml` under `LEADERBOARD.HOLOGRAM.FORMAT`. Each stat has its own block, named after the stat (for example `LEADERBOARD.HOLOGRAM.FORMAT.ELO`):

| Key | What it does |
| --- | --- |
| `TITLE-LINE-SPACING` | Vertical space between the title and the first player line |
| `LINE-SPACING` | Vertical space between player lines |
| `FORMAT` | How each player line looks, using placeholders |
| `LINES.GLOBAL` | Lines of a `global` hologram. `%top%` expands to the ranking lines |
| `LINES.LADDER` | Lines of a `ladder_static` or `ladder_dynamic` hologram. `%top%` expands to the ranking lines |

Shared keys under `LEADERBOARD.HOLOGRAM.FORMAT`:

| Key | What it does |
| --- | --- |
| `NULL-LINE` | An empty slot (no player data yet). `%number%` is the slot number |
| `NOTHING-TO-DISPLAY` | Shown when the hologram is enabled but has no data |
| `SETUP-HOLO.TITLE` | Title shown before the hologram is set up |
| `SETUP-HOLO.LINE` | Line shown before setup. `%name%` is the hologram name |

Line placeholders for `FORMAT`:

- `%placement%`: position number
- `%player%`: player name
- `%score%`: stat value
- `%division%`: full division name
- `%division_short%`: short division name
- `%group%`: group prefix/suffix

`%ladder_name%` and `%ladder_displayName%` only work in `LINES.LADDER`.

Example (ELO):

```yaml
LEADERBOARD:
  HOLOGRAM:
    FORMAT:
      NULL-LINE: "<gold>%number%. <red>N/A"
      NOTHING-TO-DISPLAY: "<red>There is nothing to display."
      ELO:
        TITLE-LINE-SPACING: 0.5
        LINE-SPACING: 0.3
        FORMAT: "<gold>%placement%. %division% | %player%<dark_gray>: <yellow>%score%"
        LINES:
          GLOBAL:
            - "<gold>ELO Top"
            - "%top%"
          LADDER:
            - "<gold>ELO Top <gray>- <yellow>%ladder_displayName%"
            - "%top%"
```

Update intervals (in `LEADERBOARD.HOLOGRAM`):

- `STATIC-UPDATE` (default 30 sec): how often `global` and `ladder_static` holograms refresh their data.
- `DYNAMIC-UPDATE` (default 10 sec): how often `ladder_dynamic` holograms switch to the next ladder.

## Showcase

<figure><img src="../.gitbook/assets/ezgif.com-gif-maker.gif" alt="Dynamic hologram example"><figcaption><p>Dynamic hologram updates</p></figcaption></figure>

<div><figure><img src="../.gitbook/assets/Képernyőfotó 2023-03-27 - 15.08.49.png" alt="Elo hologram example"><figcaption><p>Elo leaderboard</p></figcaption></figure> <figure><img src="../.gitbook/assets/Képernyőfotó 2023-03-27 - 15.25.11.png" alt="Wins hologram example"><figcaption><p>Win leaderboard</p></figcaption></figure></div>

## Notes

- On fresh servers, holograms may show placeholder or empty data until stats exist.
- Data updates automatically as matches are played and saved.

## Troubleshooting

If the hologram shows no values:

- Make sure ladders and matches are active
- Wait for the leaderboard update cycle
- Restart once if data was just imported
