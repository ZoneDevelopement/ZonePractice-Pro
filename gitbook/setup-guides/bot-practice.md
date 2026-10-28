---
description: Step-by-step guide to Bot Practice with the ZPP-Bots addon.
---

# Bot Practice

Bot Practice lets a player fight a PvP bot on a normal Basic or Build ladder and arena. ZonePractice Pro hosts the match: arena, kit, rounds, results, sidebar and spectators. The bots come from the **ZPP-Bots** addon. Without a working bot addon, bot practice is unavailable and the **Bot Practice** match type is not offered in the ladder setup.

Bot matches are training only. They do not change Elo, match history, divisions or leaderboards.

## Requirements

- [ ] ZonePractice Pro with bot practice support: API 2.8.0 or newer (API level 7).
- [ ] Paper 1.21.11, 26.1.x, 26.2 or 26.3, with Java 25.
- [ ] PacketEvents installed. ZonePractice Pro already needs it.
- [ ] The ZPP-Bots jar and a ZPP-Bots license key.
- [ ] Outbound internet access from the server on TCP port 443. The license check needs it.
- [ ] An enabled, unfrozen **Basic** or **Build** ladder with a saved kit.
- [ ] At least one enabled arena assigned to that ladder.

## Step 1: Install ZPP-Bots

1. Stop the server and put the ZPP-Bots jar into the `plugins/` folder, next to ZonePractice Pro. ZPP-Bots depends on ZonePractice Pro, so the server does not load it without it.
2. Start the server once. This creates `plugins/ZPPBots/config.yml`.
3. Stop the server, open `plugins/ZPPBots/config.yml` and set your license key:

```yaml
LICENSE:
  KEY: "paste-your-license-key-here"
```

Keep the key private. Do not post it in chat, screenshots or logs.

4. Start the server again. Run `/zppbots license status` in the console or as an operator. The state should be `VALID`. The command needs the `zppbots.license.admin` permission, which operators have by default.
5. Check the result in game: open a Basic or Build ladder's **Match Types** menu (Step 2). The **Bot Practice** button is only shown when bot practice is available.

**Moving to another server:** on the old server run `/zppbots license deactivate`, then set the key on the new server and restart it.

## Step 2: Prepare a ladder

Bot matches only run on ladders that meet these rules. Disable the ladder first, because match types and settings can only be changed while it is disabled.

1. Disable the ladder.
2. Open the ladder's main GUI and click **Match Types**. Click **Bot Practice** so it turns on. The button is only offered on **Basic** and **Build** ladders while the bot addon is available.
3. Open the ladder's **Settings** GUI. Settings can sit in category submenus (see [Ladder Setup](ladder-setup.md)). Set:
   - **Attack Cooldown** to `1x` (the default). Bot matches need the default hit delay.
   - **Start Countdown** to 0 to 30 seconds.
   - **Round End Delay** to 0 to 30 seconds.
   - **Shrinking Border** to **Disabled**. Bot matches refuse ladders with a shrinking border.
   - Optional: **Multi Round Start Countdown**. Without it, the start countdown only runs before round 1.
4. Set the kit with `/ladder set inventory <ladder>`. The ladder needs a saved kit.
5. Enable the ladder again.

Any kit item is accepted by ZPP-Bots. Bots use the items they know how to use, and other items stay unused. The ladder type is the only type limit: it must be **Basic** or **Build**.

Switching the ladder to **Ranked** keeps the **Bot Practice** match type. Bot matches never change Elo.

These ladder settings do not apply in bot matches:

- **Start Moving:** the fighters wait until the round is live, whatever this setting says.
- **Maximum match duration** (the ladder's time limit): bot matches use the bot addon's `LIMITS.MAX-MATCH-DURATION-SECONDS` instead.
- **`MATCH-SETTINGS.START-COMMAND`** commands (both the `MATCH` and `ROUND` lists) do not run.

## Step 3: Arenas

Bot matches use the ladder's normal arenas. A normal (non-build) arena can host several bot and player matches at the same time. Build arenas and their copies host one match each, and a build arena that is busy with another match is skipped.

An arena can be used for a bot match when:

- It is enabled, not frozen, and assigned to the ladder. Assign it in the arena setup (Step 5 of [Arena Setup](arena-setup.md)).
- Both spawns are inside the arena region, stand on solid ground, have free space for the head, are not in liquid and are inside the world border.
- Build arenas: when the main arena is busy, a free arena copy is used.

When a bot match starts, the core loads the arena and the chunks around it in the background, then teleports the players. The arena stays loaded until the match ends. Idle arenas keep no chunks loaded. A bot match ends only when the chunk of one of its own players or bots unloads.

The arena's **Static Border** is active in bot matches too and keeps both players and bots inside the arena. Shrinking borders are still not supported for bots.

Arena and ladder selectors show each entry that cannot be used together with its reason. When no arena is free, the chat message lists the reason for each assigned arena. The table below shows the reason keys, what they mean and how to fix them. The messages are in `BOT-PRACTICE.REASONS.*` in `language.yml`.

| Reason key | Meaning | Fix |
| --- | --- | --- |
| `LADDER-MISSING` | The ladder could not be found. | Choose the ladder again. |
| `LADDER-TYPE` | The ladder is not Basic or Build. | Use a Basic or Build ladder. |
| `LADDER-DISABLED` | The ladder is disabled. | Enable it. |
| `LADDER-FROZEN` | The ladder is frozen. | Unfreeze it. |
| `LADDER-NO-KIT` | The ladder has no saved kit. | Disable it, run `/ladder set inventory <ladder>`, then enable it. |
| `BOTS-DISABLED` | The **Bot Practice** match type is off. | Turn it on in **Match Types** (disable the ladder first). |
| `HIT-DELAY` | **Attack Cooldown** is not `1x`. | Set **Attack Cooldown** to `1x`. |
| `START-COUNTDOWN` | **Start Countdown** is outside 0 to 30 seconds. | Set it to 0 to 30. |
| `ROUND-END-DELAY` | **Round End Delay** is outside 0 to 30 seconds. | Set it to 0 to 30. |
| `BORDER` | **Shrinking Border** is enabled. | Disable it. |
| `KIT` | The kit contains items a bot addon rejects. ZPP-Bots accepts every item, so this only appears with another addon. | Remove the listed items. |
| `ARENA-MISSING` | The arena could not be found. | Choose another arena. |
| `ARENA-DISABLED` | The arena is disabled. | Enable it. |
| `ARENA-FROZEN` | The arena is frozen. | Unfreeze it. |
| `ARENA-UNASSIGNED` | The arena is not assigned to the ladder. | Assign it in the arena setup. |
| `ARENA-BUSY` | The arena is in use. | Wait for the match to finish, or use another arena. |
| `ARENA-REGION` | The arena has no valid region. | Set the arena corners again. |
| `ARENA-SPAWN-UNLOADED` | A spawn is missing or its world is not loaded. | Set both spawns. Make sure the world is loaded. |
| `ARENA-SPAWN-UNSAFE` | A spawn has no solid ground, no headroom or is outside the region. | Move the spawn to solid ground inside the region, with free space above. |
| `NO-ASSIGNED-ARENAS` | No arena is assigned to the ladder. | Assign an arena to the ladder. |
| `NO-AVAILABLE-ARENAS` | Every assigned arena has a reason from this table. | Fix the listed arenas. |

## Step 4: Players start a match

1. The player runs `/botpractice` (alias `/bots`). The permission is `zppbots.use`, which everyone has by default.
2. The setup menu opens:
   - The **difficulty** row lists **Beginner**, **Easy**, **Normal**, **Hard** and **Expert**.
   - The **play style** row lists **Default**, **Safe**, **Aggressive**, **Adaptive**, **Defensive**, **Balanced** and **Random**. Random rolls a style for each bot. If `BEHAVIOR.PLAYER-PLAY-STYLES` lists only one style, the row is hidden.
   - The menu starts on `DEFAULT-DIFFICULTY` and `BEHAVIOR.PLAY-STYLE`.
3. The player clicks **Choose kit**. The ladder selector opens and lists every enabled ladder with the **Bot Practice** match type. A ladder that cannot be used shows the reason in its lore.
4. With the `zpp.duel.selectarena` permission, the player picks the arena. Without it, the core picks a free arena.
5. With the `zpp.duel.selectrounds` permission, the round selector opens. Without it, the ladder's round count is used.
   - **Rounds:** left-click lowers and right-click raises the number of wins needed. The range is 1 to 10.
   - **Team size:** left-click lowers and right-click raises the team size. The range is 1 to 4, and the team size never drops below the party size.
6. The match starts. During the countdown the player can drink potions and eat food. A round goes live when the gate opening animation has finished. **Health Below Name** also shows the bot's health when it is on for the ladder.

### Saved kits

- Human players with saved unranked kits see the usual hotbar chooser at the start of a round. Choose a saved layout or the default kit in slot 9.
- The selected kit is used for later rounds in the match. Players without saved kits receive the ladder's default kit automatically.
- Bot opponents always use the ladder's default kit.
- Saved kits follow the existing kit editor permissions and editable-armor policy.

### Parties

- Only the party leader can start bot practice. Other members get a message.
- The party fights on one team. Bot teammates fill the team up to the team size, and the other team is all bots.
- A team match counts as one match for the active match limit.
- If the party has more than 4 players, the match cannot start.

### Results, rematch and round inventories

After a match, the chat shows the result: the outcome, the score, the kit, the fight time, hits and damage. It also shows two buttons:

- **[Rematch]** runs `/botpractice rematch`. It starts the last bot setup again.
- **[Change difficulty]** runs `/botpractice` and opens the setup menu.

The rematch works for 60 seconds after the match ends. When `MATCH-SETTINGS.REMATCH.ENABLED` is on, the lobby also gets a rematch item for the same 60 seconds. Its name shows the bot name and difficulty. See [GUIs and Cosmetics](../informations/configuration/guis-and-cosmetics.md).

In a 1v1 bot match, after each round the chat shows **[player]** and **[bot]** links. They open that round's inventory in the `/matchinv` viewer. The links and the inventories stay available for `MATCH-SETTINGS.MATCH-STATISTIC.REMOVE-AFTER` seconds after the match.

### Optional lobby item

There is no lobby item for bot practice by default. To add one, add an entry under `LOBBY-BASIC.EXTRA` in `inventories.yml`. The player runs the command when clicking the item.

```yaml
LOBBY-BASIC:
  EXTRA:
    BOT-PRACTICE:
      COMMAND: botpractice
      SLOT: 2
      ITEM:
        NAME: "<aqua>Bot Practice <gray>(Right-Click)"
        MATERIAL: IRON_SWORD
```

## Step 5: Configuration reference

### ZonePractice Pro `config.yml`

| Key | Default | Meaning |
| --- | --- | --- |
| `MATCH-SETTINGS.MATCH-TYPE-NAMES.BOT` | `<aqua><bold>Bot Practice` | Name of the match type in menus. |
| `MATCH-SETTINGS.REMATCH.ENABLED` | `true` | Gives the lobby rematch item after a bot match. |
| `MATCH-SETTINGS.MATCH-STATISTIC.REMOVE-AFTER` | `60` | Seconds the match statistics and round inventory links stay open. |
| `QUEUE.UNRANKED.SELECTOR-GUI.BOT-PRACTICE-ENABLED` | `true` | Shows the Bot Practice icon in the unranked queue menu. |
| `QUEUE.UNRANKED.SELECTOR-GUI.BOT-PRACTICE-SLOT` | `47` | Slot of the icon in the unranked queue menu. |
| `QUEUE.UNRANKED.SELECTOR-GUI.BOT-PRACTICE-COMMAND` | `botpractice` | Command run on click, without the slash. |
| `QUEUE.RANKED.SELECTOR-GUI.BOT-PRACTICE-ENABLED` | `true` | The same settings for the ranked queue menu. |
| `QUEUE.RANKED.SELECTOR-GUI.BOT-PRACTICE-SLOT` | `47` | The same settings for the ranked queue menu. |
| `QUEUE.RANKED.SELECTOR-GUI.BOT-PRACTICE-COMMAND` | `botpractice` | The same settings for the ranked queue menu. |

The queue icon is shown as a filler item while bot practice is unavailable. The icon's look comes from `GUIS.UNRANKED-GUI.ICONS.BOT-PRACTICE` and `GUIS.RANKED-GUI.ICONS.BOT-PRACTICE` in `guis.yml`.

The team size button uses `GUIS.KIT-EDITOR.DUEL-ROUND-SELECTOR.ICONS.TEAM-SIZE` in `guis.yml` (placeholder `%team_size%`).

### ZPP-Bots `plugins/ZPPBots/config.yml`

Limits, difficulty and telemetry for bots live in the ZPP-Bots config, not in ZonePractice Pro's.

| Key | Default | Range | Meaning |
| --- | --- | --- | --- |
| `LICENSE.KEY` | `""` | | Your license key. Restart after changing it. |
| `LIMITS.MAX-ACTIVE-MATCHES` | `16` | 1 to 64 | Bot matches running at the same time. |
| `LIMITS.MAX-TOTAL-BOTS` | `32` | 1 to 256 | Bots alive on the whole server at once. |
| `LIMITS.MAX-BOTS-PER-MATCH` | `7` | 1 to 7 | Bots in one match: team size × 2, minus the human players. `1` allows only 1v1. |
| `LIMITS.START-TIMEOUT-TICKS` | `200` | 20 to 1200 | Longest time a match may take to start, in ticks (20 ticks = 1 second). |
| `LIMITS.MAX-MATCH-DURATION-SECONDS` | `600` | 30 to 3600 | Longest match before it ends as a timeout. |
| `DEFAULT-DIFFICULTY` | `3` | 1 to 5 | Difficulty used when a match does not choose one. |
| `BEHAVIOR.PLAY-STYLE` | `DEFAULT` | | Style the setup menu starts on, and the style used when a match does not choose one. |
| `BEHAVIOR.PLAYER-PLAY-STYLES` | all seven styles | | Styles players can pick, in menu order. `PLAY-STYLE` must be in the list. |
| `TELEMETRY.OUTBOX-MAX-MB` | `200` | | Largest size of queued anonymous telemetry, in MB. |
| `DEBUG` | `false` | | Logs bot decisions to the console. Very noisy. |

Out-of-range limits are clamped to the range above.

### Messages and sidebar

- `language.yml`, `BOT-PRACTICE.*`: menu and match messages. The main groups are `UNAVAILABLE`, `BUSY`, `FAILED`, `TIMEOUT`, `COUNTDOWN`, `LIVE`, `ROUND-END`, `ROUND-DRAW`, `ROUND-INVENTORIES`, `REMATCH-OPPONENT`, `NO-REMATCH`, `SETUP-EXPIRED`, `TEAM-TOO-SMALL`, `PARTY-LEADER-ONLY`, `ELIMINATED`, `RESULT.*` and `REASONS.*`.
  - `BOT-PRACTICE.REMATCH-OPPONENT` uses `%bot%` and `%difficulty%`.
  - `BOT-PRACTICE.RESULT.*` uses `%difficulty%`, `%humanWins%`, `%botWins%`, `%ladder%`, `%duration%`, `%humanHits%`, `%botHits%`, `%humanDamage%` and `%botDamage%`.
  - `BOT-PRACTICE.ROUND-INVENTORIES` uses `%matchId%`, `%human_uuid%`, `%bot_uuid%`, `%round%`, `%human%` and `%bot%`.
- `sidebar.yml`, `MATCH.BOT` (your match) and `SPECTATE.MATCH.BOT` (spectators): `%botName%`, `%botDifficulty%`, `%humanWins%`, `%botWins%`; spectators also get `%humanName%`.
- ZPP-Bots `messages.yml` holds the setup menu, difficulty and play style names, the license messages and the telemetry and feedback messages.

## Step 6: Telemetry and feedback

Bot matches can be recorded anonymously to help improve the bots. When recording is active on the server, each player gets a one-time chat notice the first time they take part in a bot match. The notice links to the privacy page.

Players can opt out:

- `/botpractice telemetry off` stops recording of their bot matches.
- `/botpractice telemetry on` allows it again.
- `/botpractice telemetry` shows the current setting.

If recording is not active on the server, these commands say so.

When bot match recording is active, a player gets a chat line after a bot match with a **[Click to rate]** button. The button opens a short form with a star rating, tags for what stood out, and free text for what was good and bad. Everything is optional. Players can turn the form off with `/botpractice feedback off` and back on with `/botpractice feedback on`.

## Step 7: Capacity

Each bot costs about 0.1 to 0.3 ms of server time per tick once the server has warmed up. A new bot takes about 3 ms to spawn, and the first one after a restart takes about 230 ms.

`LIMITS.MAX-ACTIVE-MATCHES` (default 16) and `LIMITS.MAX-TOTAL-BOTS` (default 32) cap the load. When a new match would go over a limit, the player sees "All bot practice slots are in use. Try again shortly."

These measurements were taken on an Apple M4 Max with Paper 26.3, with bot pairs fighting in real time:

| Bots | Median tick | 99th percentile | Slowest tick |
| --- | --- | --- | --- |
| 0 | 1–3 ms | 5–13 ms | |
| 8 | 4.4 ms | 20.7 ms | 25.1 ms |
| 16 | 5.8 ms | 21.7 ms | 27.0 ms |
| 32 | 9.2 ms | 24.1 ms | 27.7 ms |
| 64 | 10.8 ms | 29.4 ms | 38.1 ms |

A tick has 50 ms. Player connections add load on top of this, and slower CPUs need more time per tick. Raise the limits only after checking your own server's tick times during busy hours, for example with `/mspt` or spark.

## Step 8: Troubleshooting

**The Bot Practice button is missing in Match Types.**
The ladder must be a Basic or Build ladder. The bot addon must also be available. Check `/zppbots license status` and the console for startup errors. Until the addon is available, the queue menu shows a filler item where the Bot Practice icon would be.

**The ladder is not in the selector.**
The selector lists only enabled ladders. Enable the ladder. Enabled ladders that cannot be used still appear, with the reason in their lore.

**No arena available.**
Read the reason in the chat message or the arena's lore, then use the table in Step 3. A busy arena is free again when its match ends.

**ZPP-Bots does not load, or bot practice is unavailable.**
- `LICENSE.KEY` is empty: the console and the license status say so. Set the key and restart.
- The key is invalid: check the key, then restart.
- The server cannot reach the license service: the message says the license service is unreachable and asks you to verify outbound TCP port 443. Bots resume after a successful check.
- A value in `plugins/ZPPBots/config.yml` is invalid: the console logs "Invalid bot settings configuration" and names the setting. Fix the value and restart.
- ZonePractice Pro is not installed or not loaded: ZPP-Bots depends on it.

**A match timed out.**
The message "Your bot match reached its time limit" means one of two things. Either the match did not start within `LIMITS.START-TIMEOUT-TICKS` (default 200 ticks, which is 10 seconds), or it ran longer than `LIMITS.MAX-MATCH-DURATION-SECONDS` (default 600 seconds). Raise the limit within its range, or check whether the server is lagging.

**"Could not start or continue".**
The bot match failed. Check the console for the error.

**"Your bot practice choice expired".**
The setup menu choice expires after 60 seconds. Run `/botpractice` again.

**"You have no recent bot match to play again".**
The rematch works for 60 seconds after the match ends. Start a new match with `/botpractice`.

## Step 9: Limits

- Bot matches run only on Basic and Build ladders. Other ladder types, such as Bridges and BedWars, are refused with "Bot practice only supports Basic and Build ladders".
- The hit delay must be `1x`. The start countdown and round end delay must be 0 to 30 seconds. Shrinking borders are not supported.
- A team has at most 4 fighters. A match has at most `LIMITS.MAX-BOTS-PER-MATCH` bots.
- There is no friendly fire between teammates.
- A player who is eliminated is cleared and healed, sees a message and sits out until the next round. The round ends when a whole team is eliminated.
- Round inventory links are only shown in 1v1 bot matches.
- A human player's ender pearl can only teleport inside the bot arena. Other pearl teleports are cancelled.
- On Build ladders, block changes made during a round are rolled back between rounds.
- Bots are server-side players without a network connection. Packet-level anticheats do not see their inputs.
- Bots use the kit items they know how to use. Other items stay unused.
- Riptide tridents only work in water or rain, like for players.
