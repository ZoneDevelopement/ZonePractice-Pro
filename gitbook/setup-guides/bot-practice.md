# Bot Practice

Bot practice lets a player fight a PvP bot on a normal ladder and arena. ZonePractice Pro hosts the match: arena, kit, rounds, results, sidebar and spectators. The bots themselves come from a bot addon, such as ZPP-Bots. Without an addon, bot practice stays unavailable and the **Bot Practice** match type is hidden.

Bot matches are training only. They never change Elo, ranked or unranked limits, wins, losses, streaks, experience or match history.

## Requirements

- A bot addon installed next to ZonePractice Pro. ZPP-Bots needs Java 25 and Paper 1.21.11 or 26.x; see its README.
- A **BASIC** or **BUILD** ladder that is enabled and not frozen, with a saved kit.
- At least one enabled arena assigned to that ladder. Build arenas are supported and use free arena copies.

## Step 1: Prepare the ladder

1. Disable the ladder (match types can only be changed while it is disabled).
2. Open the ladder main GUI, click **Match Types** and turn on **Bot Practice**. The button only shows on BASIC and BUILD ladders while a bot addon is loaded.
3. Check the settings bots support:
   - Hit delay (attack cooldown modifier) must be the default `1x`.
   - Start countdown and round end delay must be 0 to 30 seconds.
   - The shrinking border must be off.
4. With ZPP-Bots, save a kit that contains swords, armor, a shield, a bow with plain arrows, ender pearls, food (cooked beef or porkchops, bread, golden carrots, golden apples, enchanted golden apples), healing, regeneration, speed, strength or fire resistance potions (drinkable or splash), experience bottles and totems. Axes, crossbows, debuff and lingering potions, tipped arrows, blocks and other items are rejected. Bots conservatively chase with hotbar pearls at 12–22 blocks when above 4 hearts, and throw only when a safe, flat landing is available; the ladder's pearl cooldown applies. Human players can use normal pearls, with teleports kept inside the bot arena.
5. Enable the ladder again.

Switching a ladder to Ranked keeps the Bot Practice match type. Bot matches never count as ranked.

These ladder features are not used in bot matches: the shrinking border, start-moving, below-name health and the ladder's maximum match duration. Bot matches use `BOT-PRACTICE.MAX-MATCH-DURATION-SECONDS` instead.

## Step 2: Arenas

Bot matches use the ladder's normal arenas, one bot match per arena. They need an arena whose spawns are safe: inside the arena region, above the dead zone, with solid ground and room to stand. Arena and ladder selectors show eligible entries with the reason each rejected entry cannot be used. When no safe arena is free, the player sees the available arena denial reasons.

Bot rounds wait for the configured gate opening animation to finish before either fighter can move. The countdown still allows buff preparation.

## Step 3: How players start

With ZPP-Bots, players run `/botpractice` (alias `/bots`, permission `zppbots.use`, default for everyone) and pick a difficulty. Then the normal duel menus open:

1. The ladder selector shows enabled ladders, including blocked entries; each blocked entry explains its reason in the item lore and chat.
2. Players with `zpp.duel.selectarena` choose the arena; others get a free arena automatically.
3. Players with `zpp.duel.selectrounds` choose the wins needed (1 to 10); others play the ladder's rounds.

After the match the player gets a result in chat with **[Rematch]** and **[Change difficulty]** buttons. When `MATCH-SETTINGS.REMATCH.ENABLED` is on, the lobby rematch item also starts the same bot match for 60 seconds.

After every completed round, chat offers inventory links for the player and bot. They open that round's page in the existing `/matchinv` viewer. The links remain available after the match for `MATCH-SETTINGS.MATCH-STATISTIC.REMOVE-AFTER` seconds.

There is no default lobby item for bot practice. To add one, put an entry under `LOBBY-BASIC.EXTRA` in `inventories.yml`:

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

## Configuration

`config.yml`:

| Key | Default | Range | Meaning |
| --- | --- | --- | --- |
| `BOT-PRACTICE.MAX-ACTIVE-MATCHES` | `16` | 1–64 | Bot matches that can run at once. Further players get `BOT-PRACTICE.CAPACITY`. |
| `BOT-PRACTICE.START-TIMEOUT-TICKS` | `200` | 20–1200 | Ticks a reserved match may take to prepare the arena and bot before it is cancelled. |
| `BOT-PRACTICE.MAX-MATCH-DURATION-SECONDS` | `600` | 30–3600 | Live time after which the match closes with `BOT-PRACTICE.TIMEOUT`. |
| `MATCH-SETTINGS.MATCH-TYPE-NAMES.BOT` | `Bot Practice` | | Name of the match type in menus. |

A value of the wrong type or outside its range disables bot practice, and the console says so.

Messages are under `BOT-PRACTICE` in `language.yml`. Eligibility details are customizable under `BOT-PRACTICE.REASONS.*`; `%items%` lists kit contents the bot addon rejects, `%ladder%` and `%arena%` identify entries, and `%reasons%` lists arena denial details. Legacy API error keys remain available, including `NO-ARENA` and `UNSUPPORTED-KIT`. The result message is `BOT-PRACTICE.RESULT`. `BOT-PRACTICE.ROUND-INVENTORIES` formats the per-round inventory links and supports `%matchId%`, `%human_uuid%`, `%bot_uuid%`, `%round%`, `%human%` and `%bot%`. The sidebar uses `MATCH.BOT` and `SPECTATE.MATCH.BOT` in `sidebar.yml`, with `%botName%` and `%botDifficulty%`.

## Capacity

Each bot match runs one bot. The default of 16 leaves a lot of headroom. On an Apple M4 Max with Paper 26.3, bot pairs fighting in real time gave these tick times (a tick has 50 ms):

| Bots | Median tick | 99th percentile | Slowest tick |
| --- | --- | --- | --- |
| 0 | 1–3 ms | 5–13 ms | |
| 8 | 4.4 ms | 20.7 ms | 25.1 ms |
| 16 | 5.8 ms | 21.7 ms | 27.0 ms |
| 32 | 9.2 ms | 24.1 ms | 27.7 ms |
| 64 | 10.8 ms | 29.4 ms | 38.1 ms |

The bots' decisions cost about 0.1–0.3 ms per bot per tick once the server has warmed up. A new bot takes about 3 ms to spawn; the very first one after a restart takes about 230 ms. Players' own connections add load on top of this, and slower CPUs need more time per tick. Raise the limit only after checking your server's tick times (for example with `/mspt` or spark) during busy hours.

## Teams

Parties can fight bots. The party leader starts the match; other party members cannot. The party joins team 1 and bot teammates fill it up to the team size. The other team is all bots. Pick the team size (1–4) in the round selector. It never drops below the party size, so a party of 3 always plays at least 3v3. A party larger than 4 cannot start.

- A player who is eliminated flies as a spectator until the next round. A round ends when a whole team is eliminated.
- There is no friendly fire between teammates.
- A team match counts as one match for the active match limit.

Related messages in `language.yml` under `BOT-PRACTICE`: `TEAM-TOO-SMALL`, `PARTY-LEADER-ONLY` and `ELIMINATED`. The team size button is `GUIS.KIT-EDITOR.DUEL-ROUND-SELECTOR.ICONS.TEAM-SIZE` in `guis.yml` (placeholder `%team_size%`).

## Limits

- Bots fight with swords, bows, armor, shields, food, ender pearls and the potions above. Rod, debuff-potion and minigame ladders are not supported.
- On Build ladders every block placed or broken in the arena, by players or bots, is reset between rounds. Whether bots themselves build depends on the bot addon.
- A match has at most 4 fighters per team (see Teams).
- Bots are server-side players. Packet-level anticheats do not see their inputs, so they cannot check them.
