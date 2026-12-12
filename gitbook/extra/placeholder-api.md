---
description: PlaceholderAPI placeholders provided by ZonePractice.
---

# Placeholder API

ZonePractice registers two PlaceholderAPI identifiers: `zpp` and `zppro`. They expose the same placeholders, so either form works. For example, `%zpp_wins_global%` and `%zppro_wins_global%` both return a player's global win count.

## Install and use

1. Install [PlaceholderAPI](https://www.spigotmc.org/resources/placeholderapi.6245/) on the server.
2. Install ZonePractice and start the server with both plugins enabled. PlaceholderAPI must be available when ZonePractice registers its expansions.
3. Put the placeholders below into a PlaceholderAPI-compatible scoreboard, tab list, chat format, or other plugin setting. Use the `%...%` form shown in the tables.

The ordinary placeholders are requested with a player context: PlaceholderAPI supplies the player whose values should be shown. This includes player statistics and the placeholders in **General**. Queue and match counts are server-wide values, but ZonePractice still looks up the requesting player's profile before resolving them; they may stay unresolved when that profile is unavailable. `%zpp_ping%`, `%zpp_nametag_color%` and `%zpp_queue_ladder%` are handled before that profile lookup, with their own conditions described below.

Use the relational form `%rel_zpp_nametag_color%` in a PlaceholderAPI feature that supports relational placeholders. The relational request returns the color for the **second** player in the pair; the first player is not used. The `rel_` prefix is supplied by PlaceholderAPI, so keep it outside the expansion identifier.

## Placeholder syntax

- Replace `<ladder>` with the ladder's name as ZonePractice recognizes it. Replace `<arena>` with the FFA arena name.
- Ladder and arena names cannot contain underscores in these placeholders. The expansion splits parameters on `_`, so an underscore makes the name ambiguous and the lookup will not resolve correctly.
- Keep the fixed placeholder keywords and suffixes lowercase as shown. Replace `<ladder>` and `<arena>` with their configured names; ladder and FFA arena lookups are case-insensitive. `<1-10>` is a leaderboard position from 1 through 10, inclusive.
- In ladder win/loss placeholders, `_u` means unranked and `_r` means ranked. They are mode selectors, not part of the ladder name.
- For leaderboard placeholders, `_k` returns the player name at that position and `_v` returns that entry's numeric value (wins or Elo, depending on the leaderboard).

Examples:

```text
%zpp_wins_ladder_NoDebuff_u%
%zpp_elo_ladder_NoDebuff%
%zpp_lb_ladder_NoDebuff_wins_1_k%
%zpp_lb_ladder_NoDebuff_wins_1_v%
%zpp_ffa_Soup_players%
```

The names in these examples are illustrative; use names configured on your server.

## General

| Placeholder | What it returns | Resolution details |
| --- | --- | --- |
| `%zpp_in_queue%` | Number of players currently queued across all queues. | Server-wide count; still requires the requesting player's profile to be available. |
| `%zpp_in_queue_<ladder>%` | Number of players queued for the named ladder. | Unresolved if the ladder name is not recognized. |
| `%zpp_queue_ladder%` | Display name of the ladder the player is queued for. With several queued ladders it rotates every two seconds, like the head icon. | Empty when the player is offline or not in a ladder queue. |
| `%zpp_in_fight%` | Number of players currently in live matches. | Server-wide count; still requires the requesting player's profile to be available. |
| `%zpp_in_fight_<ladder>%` | Number of players currently in live matches on the named ladder. | Unresolved if the ladder name is not recognized. |
| `%zpp_ping%` | Requesting online player's ping in milliseconds. | Returns `N/A` when the player is offline. This placeholder does not require a profile. |
| `%zpp_player_head%` | Requesting player's head as the MiniMessage tag `<head:Name>`. | Renders as a head only where the text is parsed as MiniMessage after PlaceholderAPI (ZonePractice sidebars, action bar and messages, or another MiniMessage-aware plugin). Does not require a profile. |
| `%zpp_opponent_head%` | Duel opponent's head as the MiniMessage tag `<head:Name>`. | Empty when the player is not in a live duel. Same MiniMessage requirement as `%zpp_player_head%`. |

## Group

These values come from the requesting player's current profile and group. The name is the group's configured display name; prefix and suffix are serialized as MiniMessage. They can contain markup such as `<gold>` rather than plain text, so the plugin displaying them must support MiniMessage or otherwise parse that format.

| Placeholder | What it returns | When it is unresolved |
| --- | --- | --- |
| `%zpp_group_name%` | Group display name. | The player's profile or group is unavailable. |
| `%zpp_group_prefix%` | Group prefix as MiniMessage text. | The player's profile or group is unavailable. |
| `%zpp_group_suffix%` | Group suffix as MiniMessage text. | The player's profile or group is unavailable. |
| `%zpp_group_limit_u%` | Group's configured daily unranked limit. | The player's profile or group is unavailable. |
| `%zpp_group_limit_r%` | Group's configured daily ranked limit. | The player's profile or group is unavailable. |

## Division

Division placeholders use the division stored in the requesting player's stats. That global division is calculated from global XP, wins, and Elo according to the division settings. All three are unresolved when the profile or division is missing.

| Placeholder | What it returns |
| --- | --- |
| `%zpp_division_short%` | Short division name, for example `B1` or `S2`. |
| `%zpp_division_full%` | Full division name, for example `Bronze I` or `Silver II`. |
| `%zpp_division_weight%` | Numeric division weight used for sorting, as configured by the division system. |

## Match and best ladder

These placeholders use the requesting target player's own ladder stats, so they can be used in nametags to show each player's own values. Ladder display names and division names are returned as configured and may contain MiniMessage markup.

| Placeholder | What it returns |
| --- | --- |
| `%zpp_match_ladder_name%` | Display name of the target player's current match ladder. |
| `%zpp_match_ladder_elo%` | Elo for that ladder. |
| `%zpp_match_ladder_division_full%` | Full division name selected from that ladder's Elo. |
| `%zpp_match_ladder_division_short%` | Short division name selected from that ladder's Elo. |
| `%zpp_best_ladder_name%` | Display name of the target player's highest-Elo eligible ladder. |
| `%zpp_best_ladder_elo%` | Current Elo on that ladder. |
| `%zpp_best_ladder_division_full%` | Full division name selected from that ladder's Elo. |
| `%zpp_best_ladder_division_short%` | Short division name selected from that ladder's Elo. |

The match group is available while the target is assigned to a live match, including its countdown and end phase until removed. It works for any match using a normal ladder, including an unranked match on a ladder that supports ranked play. It has no match values in the lobby, when offline or spectating, or in FFA/custom matches. On an unranked-only ladder, only the name is available.

The best ladder is selected from enabled ranked ladders where the target has at least one ranked win or loss. The highest current Elo wins; equal Elo uses the ladder name in case-insensitive alphabetical order. If no ladder qualifies, recognized values are empty. Division values use only the selected ladder's Elo and `divisions.yml` `REQUIREMENTS.ELO`, regardless of the global `REQUIRE.WINS` or `REQUIRE.ELO` settings. This is a derived ladder division, not the stored global division; duplicate Elo thresholds use the later entry in the division system's sorted order, and a missing tier returns an empty value.

Recognized values that are unavailable return an empty string. A missing profile or an unknown/malformed suffix remains unresolved. Both `zpp` and `zppro` identifiers support these placeholders. For example, `%zpp_match_ladder_division_short%` can show each nametag's division in its current match, while `%zpp_best_ladder_name% (%zpp_best_ladder_elo%)` can display the player's best ladder and Elo.

## Statistics

Global statistics are calculated from the player's enabled ladders. Ranked and unranked totals include enabled ladders in the corresponding mode. These placeholders need a requesting player with a profile.

### Kills, deaths, and streaks

| Placeholder | What it returns | Resolution details |
| --- | --- | --- |
| `%zpp_kills_global%` | Total kills across enabled ladders. | Returns `0` when there are no kills. |
| `%zpp_deaths_global%` | Total deaths across enabled ladders. | Returns `0` when there are no deaths. |
| `%zpp_killstreak%` | Current FFA kill streak. | The plugin's current profile statistic; it is reset on death, leaving FFA, or changing ladder. |
| `%zpp_killstreak_best_global%` | Best FFA kill streak across ladders. | Returns the stored best streak. |
| `%zpp_killstreak_best_ladder_<ladder>%` | Best FFA kill streak for the named ladder. | Unresolved if the ladder name is not recognized. |

### Wins and losses

The `_global_u` and `_global_r` forms return global unranked and ranked totals respectively. The shorter `_ranked` and `_unranked` forms return those same mode totals. Per-ladder forms select the mode with `_u` or `_r`.

| Placeholder | What it returns | When it is unresolved |
| --- | --- | --- |
| `%zpp_wins_global%` | Total wins across ranked and unranked modes. | — |
| `%zpp_wins_ranked%` | Total ranked wins. | — |
| `%zpp_wins_unranked%` | Total unranked wins. | — |
| `%zpp_wins_global_u%` | Total unranked wins. | — |
| `%zpp_wins_global_r%` | Total ranked wins. | — |
| `%zpp_wins_ladder_<ladder>_u%` | Unranked wins on the named ladder. | Ladder is not recognized. |
| `%zpp_wins_ladder_<ladder>_r%` | Ranked wins on the named ladder. | Ladder is not recognized or is not ranked. |
| `%zpp_losses_global%` | Total losses across ranked and unranked modes. | — |
| `%zpp_losses_ranked%` | Total ranked losses. | — |
| `%zpp_losses_unranked%` | Total unranked losses. | — |
| `%zpp_losses_global_u%` | Total unranked losses. | — |
| `%zpp_losses_global_r%` | Total ranked losses. | — |
| `%zpp_losses_ladder_<ladder>_u%` | Unranked losses on the named ladder. | Ladder is not recognized. |
| `%zpp_losses_ladder_<ladder>_r%` | Ranked losses on the named ladder. | Ladder is not recognized or is not ranked. |

An unranked ladder has no ranked win/loss value, so its `_r` placeholders are unresolved. An unrecognized ladder name is unresolved for either mode.

### Ratios and win rates

| Placeholder | What it returns | Resolution details |
| --- | --- | --- |
| `%zpp_kdr_global%` | Global kills-to-deaths ratio. | Rounded ratio; if deaths are zero, returns the kill count (including `0` when both are zero). |
| `%zpp_winrate_global%` | Global win rate as a percentage from 0 to 100. | Returns `0` when there are no wins or losses. |
| `%zpp_winrate_ranked%` | Ranked win rate as a percentage from 0 to 100. | Returns `0` when there are no ranked wins or losses. |
| `%zpp_winrate_unranked%` | Unranked win rate as a percentage from 0 to 100. | Returns `0` when there are no unranked wins or losses. |

### Elo

| Placeholder | What it returns | When it is unresolved |
| --- | --- | --- |
| `%zpp_elo_global%` | Average Elo across the player's enabled ranked ladders, using integer division. | Returns `0` when the player has no enabled ranked ladders. |
| `%zpp_elo_ladder_<ladder>%` | Elo for the named ranked ladder. | Ladder is not recognized or is not ranked. |

## Leaderboards

Leaderboards expose positions 1 through 10. Global placeholders select the global wins or Elo leaderboard; ladder placeholders select that ladder's wins or Elo leaderboard.

| Placeholder form | `_k` returns | `_v` returns |
| --- | --- | --- |
| `%zpp_lb_global_wins_<1-10>_<k-or-v>%` | Player name at the position. | Win count at the position. |
| `%zpp_lb_global_elo_<1-10>_<k-or-v>%` | Player name at the position. | Elo value at the position. |
| `%zpp_lb_ladder_<ladder>_wins_<1-10>_<k-or-v>%` | Player name at the position. | Win count at the position. |
| `%zpp_lb_ladder_<ladder>_elo_<1-10>_<k-or-v>%` | Player name at the position. | Elo value at the position. |

The requesting player's own position is available as well. It is a 1-based number, and it is empty when the player is not ranked on that leaderboard.

| Placeholder form | What it returns |
| --- | --- |
| `%zpp_lb_global_<wins-or-elo>_position%` | The requesting player's own position on the global wins or Elo leaderboard. |
| `%zpp_lb_ladder_<ladder>_<wins-or-elo>_position%` | The requesting player's own position on that ladder's wins or Elo leaderboard. |

For example, `%zpp_lb_global_wins_1_k%` returns the first player's name and `%zpp_lb_global_wins_1_v%` returns that player's win count. A position beyond the current leaderboard size is unresolved. Positions outside 1–10, an unknown ladder, or an unsupported leaderboard type are also unresolved. Ladder leaderboard placeholders require a player context/profile, as do the other ordinary expansion requests.

## FFA

Replace `<arena>` with an FFA arena name. These counts are for the named arena, independent of the requesting player's own FFA state.

| Placeholder | What it returns | When it is unresolved |
| --- | --- | --- |
| `%zpp_ffa_<arena>_players%` | Number of players in that arena's FFA. | Arena is unknown, its FFA is not running/open, or the player profile needed for the request is unavailable. |
| `%zpp_ffa_<arena>_spectators%` | Number of spectators in that arena's FFA. | Arena is unknown, its FFA is not running/open, or the player profile needed for the request is unavailable. |

## Nametag color

| Placeholder | What it returns | Resolution details |
| --- | --- | --- |
| `%zpp_nametag_color%` | MiniMessage color tag for the requesting player, such as `<red>`. | Uses the player's team color while they are in a non-FFA team match; otherwise uses their lobby nametag color. If no profile is available for the lobby fallback, it is unresolved. |
| `%rel_zpp_nametag_color%` | MiniMessage color tag for the second player in a relational request. | Requires PlaceholderAPI relational-placeholder support and a non-null second player. The first player is not used. |
| `%rel_zpp_match_color%` | MiniMessage color tag for the second player relative to the first: the ally color for the same player or a teammate in the same live match, the enemy color for an opponent in that match. | Colors come from `MATCH-SETTINGS.MATCH-COLOR` in config.yml (`ALLY` default `<green>`, `ENEMY` default `<red>`). Empty outside a shared live match, so it adds nothing there. Requires PlaceholderAPI relational-placeholder support, and a plugin that supports relational placeholders. |

Both forms return a MiniMessage color tag, not a rendered color code. `%zpp_nametag_color%` is handled separately from the other profile placeholders; an offline player may still resolve through the lobby color if ZonePractice has a profile available. The relational form uses the second, target player and follows the same team-color/lobby-color selection.

For TAB or nametag formats, place `%rel_zpp_match_color%` after the rank color, e.g. `%luckperms_prefix%%rel_zpp_match_color%`, so the match color overrides the rank color only during matches.

## If a placeholder stays visible

For placeholders that return no value, the expansion returns `null`; PlaceholderAPI generally leaves the original token visible. Check that PlaceholderAPI and ZonePractice are installed and enabled, that the request has the needed player context/profile, and that ladder, arena, rank, and position parameters match the forms above. Common unresolved cases are a missing profile or division, a ladder without ranked mode for a ranked-only value, a closed FFA, an empty leaderboard position, an underscore in a ladder or arena name, and a leaderboard position outside 1–10. Placeholders of a mode switched off with `QUEUE.RANKED.ENABLED` or `QUEUE.UNRANKED.ENABLED` (ranked/unranked totals and Elo, including the Elo leaderboards) return an empty string. Ping is the exception: an offline player receives the literal `N/A`.

## Sidebar and message placeholders

These placeholders are built into ZonePractice, so PlaceholderAPI is not needed. They only work inside ZonePractice's own files: `sidebar.yml`, `language.yml`, and `inventories.yml`. Other plugins (scoreboards, tab lists, chat formats) do not resolve them. Use the PlaceholderAPI placeholders above there.

Head placeholders render the player's head inside the text. Like other head tags, they need a 1.21.9+ client.

### Lobby and queue

| Placeholder | What it shows |
| --- | --- |
| `%onlinePlayers%` | Players online on the server. |
| `%inFightPlayers%` | Players currently in matches. |
| `%inQueuePlayer%` | Number of players in queue. A player queued for several ladders (multi-queue) counts once per ladder. |
| `%division%` / `%division_short%` | Your division, full or short name. |
| `%weightClass%` | Ranked or unranked, for the queue you are in. |
| `%ladderDisplayName%` | Display name of the ladder you are queued for. |
| `%multiQueueLabel%` / `%multiQueueCurrentLadder%` | Multi-ladder queue label and the ladder currently shown. |
| `%elapsedTime%` | Time spent in the queue. |
| `%partyLeaderNameOnly%` | Party leader's name, without prefix or suffix. |
| `%members%` / `%maxMember%` | Party member count and party size limit. |
| `%eventName%` / `%maxPlayer%` | Event name and its player cap. |
| `%player%` / `%timeLeft%` | Players in the event queue and the start countdown. `%timeLeft%` shows `0` when no countdown runs. |

### Duel

| Placeholder | What it shows |
| --- | --- |
| `%enemyName%` / `%enemyNameOnly%` | Opponent's name, with or without prefix and suffix. |
| `%your_player_head%` | Your head, rendered inline. |
| `%enemy_player_head%` | Opponent's head, rendered inline. Empty if there is no opponent. |
| `%ping%` / `%enemyPing%` | Your ping and your opponent's ping in ms. `%enemyPing%` shows `N/A` when the opponent is offline. |
| `%roundDuration%` | Time of the current round. |
| `%rounds%` / `%roundsNumber%` | Your won rounds as symbols, or as a number. |
| `%enemyRounds%` / `%enemyRoundsNumber%` | Opponent's won rounds as symbols, or as a number. |
| `%playerTeamColor%` / `%enemyTeamColor%` | Team color tag. Put it before a name or count, e.g. `%enemyTeamColor%%enemyRounds%`. |
| `%ladder%` / `%arena%` | Ladder and arena display names. |

Ladder-specific duel lines (Boxing, Bedwars and similar) can also use:

| Placeholder | What it shows |
| --- | --- |
| `%hits%` / `%enemyHits%` / `%overAllHits%` | Your hits, opponent's hits, and the total hits of both. |
| `%playerBedStatus%` / `%enemyBedStatus%` | Bed status for you and your opponent, using the `BED-STATUS` symbols. |
| `%playerGhastHealth%` / `%enemyGhastHealth%` | Ghast PvP: your and the enemy team's ghast health in hearts, using `MATCH.GHAST-HEALTH` (`DEAD` once killed). |

### Party Split, Party vs Party and Party FFA

| Placeholder | What it shows |
| --- | --- |
| `%team1name%` / `%team2name%` | Team name (Party Split). |
| `%team1color%` / `%team2color%` | Team color tag (Party Split). |
| `%team1players%` / `%team1alivePlayers%` | Players on the team and players still alive. Same for `team2`. |
| `%team1rounds%` / `%team1roundsNumber%` | Team's won rounds as symbols, or as a number. Same for `team2`. |
| `%partyTeamName%` / `%partyTeamColor%` | Your party's name and color tag (Party vs Party). |
| `%partyTeamPlayers%` / `%partyTeamAlivePlayers%` | Players in your party and players still alive. |
| `%partyTeamRounds%` / `%partyTeamRoundsNumber%` | Your party's won rounds as symbols, or as a number. |
| `%enemyTeamName%` / `%enemyTeamColor%` | Opponent party's name and color tag (Party vs Party). |
| `%enemyTeamPlayers%` / `%enemyTeamAlivePlayers%` | Opponent party's players and players still alive. |
| `%enemyTeamRounds%` / `%enemyTeamRoundsNumber%` | Opponent party's won rounds as symbols, or as a number. |
| `%partyLeader%` / `%partyLeaderNameOnly%` | Your party leader's name, with or without prefix and suffix. |
| `%enemyPartyLeader%` / `%enemyPartyLeaderNameOnly%` | Opponent party leader's name, with or without prefix and suffix. |
| `%players%` / `%alivePlayers%` | Players in a Party FFA, and players still alive. |
| `%player1%` to `%player3%` | Top three players in a Party FFA, ranked by won rounds. `%player1rounds%` and `%player1roundsNumber%` give their rounds. |

Party Split and Party vs Party ladder lines can also use `%team1BedStatus%`, `%team2BedStatus%`, `%partyTeamBedStatus%`, `%enemyTeamBedStatus%`, `%team1boxingHits%`, `%team2boxingHits%`, `%partyTeamBoxingHits%`, `%enemyTeamBoxingHits%`, `%team1GhastHealth%` and `%team2GhastHealth%`.

Ladder sections under `MATCH.LADDER` and `SPECTATE.MATCH.LADDER` are matched by ladder name first, then by ladder type, so `GHAST_PVP` applies to every Ghast PvP ladder.

### FFA

| Placeholder | What it shows |
| --- | --- |
| `%players%` / `%spectators%` | Players and spectators in the FFA. The spectator line is hidden when the spectator menu is disabled. |
| `%nextReset%` | Time until the arena resets. `N/A` when the arena has no build rollback. |
| `%ladder%` / `%arena%` | Ladder and arena display names. |
| `%kills%` / `%deaths%` | Your kills and deaths in the FFA. |
| `%ping%` | Your ping in ms. |

### Event

| Placeholder | Events | What it shows |
| --- | --- | --- |
| `%players%` | All | Players at the start of the event. |
| `%alivePlayers%` | All | Players still in the event. |
| `%duration%` | LMS, OITC, Juggernaut | Event timer. |
| `%timeLeft%` | Brackets, Sumo, Splegg | Time left in the event. |
| `%round%` | Brackets, Sumo | Current round number. |
| `%enemy%` | Brackets, Sumo | Your current opponent's name. |
| `%topPlayer%` / `%topScore%` | OITC | Player with the highest points and their points. |
| `%lives%` | OITC | Your remaining lives. |
| `%explosionTime%` | TNT Tag | Time until the next explosion. |
| `%firedEggs%` / `%brokenBlocks%` | Splegg | Eggs you fired and blocks you broke. |

### Spectator

Spectator sidebars use the match and event placeholders above where they apply. The `SPECTATE` section of `sidebar.yml` shows which ones each situation uses. Spectator duel lines also have:

| Placeholder | What it shows |
| --- | --- |
| `%player1%` / `%player2%` | Duel players' names. `%player1NameOnly%` and `%player2NameOnly%` omit prefix and suffix. |
| `%player1rounds%` / `%player2rounds%` | Each duel player's won rounds as symbols. |
| `%player1ping%` / `%player2ping%` | Each duel player's ping in ms. |

### Admin extension

These lines show only to players with the `zpp.admin.scoreboard` permission.

| Placeholder | What it shows |
| --- | --- |
| `%tps%` | Server TPS over the last minute. |
| `%arenas%` | Number of arenas. |
| `%enabledArenas%` | Number of enabled arenas, regular and FFA. |

### Messages and menus

- All duel messages in `language.yml` (`MATCH.DUEL`: start, round end, draw and match end) support every placeholder in the Duel table above, resolved for each player, e.g. `%rounds% <gray>- %enemyRounds%` in `MATCH-END-ROUND`. Spectators see the message as player 1 sees it. A placeholder the message already fills keeps that value: `%rounds%` in the start messages is the number of rounds needed to win, and `%player%` in `MATCH-END-ROUND` is the round winner.
- The rematch item in `inventories.yml` supports `%opponent%` and `%opponent_head%` in its `NAME` and `LORE`.
- The public party broadcast (`PARTY.BROADCAST-MSG` in `language.yml`) supports `%player%` (leader), `%memberSize%`, `%maxPlayerLimit%` and `%slotsLeft%` (free slots left). Each public party broadcast plays `SOUNDS.PARTY_BROADCAST` to the players who receive it; it is off by default (`ENABLED: false`).

PlaceholderAPI has no enemy head, your head, or party-match placeholders. Team, party and opponent values above exist only in ZonePractice's own files.
