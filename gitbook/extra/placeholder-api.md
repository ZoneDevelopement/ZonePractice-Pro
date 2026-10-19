---
description: PlaceholderAPI placeholders provided by ZonePractice.
---

# Placeholder API

ZonePractice registers both identifiers:

* `zpp`
* `zppro`

So `%zpp_x%` and `%zppro_x%` both work.

## General placeholders

| Placeholder               | Description                                                      |
| ------------------------- | ---------------------------------------------------------------- |
| `%zpp_in_queue%`          | Total players currently in queue                                 |
| `%zpp_in_queue_<ladder>%` | Queue size for a specific ladder                                 |
| `%zpp_in_fight%`          | Total players currently in matches                               |
| `%zpp_in_fight_<ladder>%` | Players currently in matches for a specific ladder               |
| `%zpp_ping%`              | Player's ping in milliseconds (`N/A` when the player is offline) |

## Group placeholders

| Placeholder           | Description                   |
| --------------------- | ----------------------------- |
| `%zpp_group_name%`    | Player's group name           |
| `%zpp_group_prefix%`  | Player's group prefix         |
| `%zpp_group_suffix%`  | Player's group suffix         |
| `%zpp_group_limit_u%` | Player's daily unranked limit |
| `%zpp_group_limit_r%` | Player's daily ranked limit   |

## Division placeholders

| Placeholder             | Description                                                  |
| ----------------------- | ------------------------------------------------------------ |
| `%zpp_division_short%`  | Short division name (e.g. B1, S2)                            |
| `%zpp_division_full%`   | Full division name (e.g. Bronze I, Silver II)                |
| `%zpp_division_weight%` | Division numerical weight for tablist sorting (e.g. 1, 2, 3) |

## Win/loss placeholders

| Placeholder                             | Description                                                                      |
| --------------------------------------- | -------------------------------------------------------------------------------- |
| `%zpp_kills_global%`                    | Total global kills                                                               |
| `%zpp_deaths_global%`                   | Total global deaths                                                              |
| `%zpp_killstreak%`                      | Current FFA kill streak (resets on death, leaving FFA or changing ladder)        |
| `%zpp_killstreak_best_global%`          | Best FFA kill streak across all ladders                                          |
| `%zpp_killstreak_best_ladder_<ladder>%` | Best FFA kill streak on a specific ladder                                        |
| `%zpp_wins_global%`                     | Total global wins                                                                |
| `%zpp_wins_ranked%`                     | Total ranked wins                                                                |
| `%zpp_wins_unranked%`                   | Total unranked wins                                                              |
| `%zpp_wins_global_u%`                   | Global unranked wins                                                             |
| `%zpp_wins_global_r%`                   | Global ranked wins                                                               |
| `%zpp_wins_ladder_<ladder>_u%`          | Unranked wins on a specific ladder                                               |
| `%zpp_wins_ladder_<ladder>_r%`          | Ranked wins on a specific ladder                                                 |
| `%zpp_losses_global%`                   | Total global losses                                                              |
| `%zpp_losses_ranked%`                   | Total ranked losses                                                              |
| `%zpp_losses_unranked%`                 | Total unranked losses                                                            |
| `%zpp_losses_global_u%`                 | Global unranked losses                                                           |
| `%zpp_losses_global_r%`                 | Global ranked losses                                                             |
| `%zpp_losses_ladder_<ladder>_u%`        | Unranked losses on a specific ladder                                             |
| `%zpp_losses_ladder_<ladder>_r%`        | Ranked losses on a specific ladder                                               |
| `%zpp_kdr_global%`                      | Global kills/deaths ratio; kills when deaths are zero, 0 when there are no stats |
| `%zpp_winrate_global%`                  | Global win rate as a percentage from 0–100 (0 when there are no stats)           |
| `%zpp_winrate_ranked%`                  | Ranked win rate as a percentage from 0–100 (0 when there are no stats)           |
| `%zpp_winrate_unranked%`                | Unranked win rate as a percentage from 0–100 (0 when there are no stats)         |

## Elo placeholders

| Placeholder                 | Description                                           |
| --------------------------- | ----------------------------------------------------- |
| `%zpp_elo_global%`          | Global elo rating (sum of all enabled ranked ladders) |
| `%zpp_elo_ladder_<ladder>%` | Elo rating on a specific ranked ladder                |

## Leaderboard placeholders

Global leaderboards:

* `%zpp_lb_global_wins_<1-10>_k%` — player name at position
* `%zpp_lb_global_wins_<1-10>_v%` — win count at position
* `%zpp_lb_global_elo_<1-10>_k%` — player name at position
* `%zpp_lb_global_elo_<1-10>_v%` — elo at position

Per ladder:

* `%zpp_lb_ladder_<ladder>_wins_<1-10>_k%` — player name at position
* `%zpp_lb_ladder_<ladder>_wins_<1-10>_v%` — win count at position
* `%zpp_lb_ladder_<ladder>_elo_<1-10>_k%` — player name at position
* `%zpp_lb_ladder_<ladder>_elo_<1-10>_v%` — elo at position

## FFA placeholders

| Placeholder                    | Description                     |
| ------------------------------ | ------------------------------- |
| `%zpp_ffa_<arena>_players%`    | Player count in an FFA arena    |
| `%zpp_ffa_<arena>_spectators%` | Spectator count in an FFA arena |

## Nametag color placeholders

| Placeholder               | Description                                                                                        |
| ------------------------- | -------------------------------------------------------------------------------------------------- |
| `%zpp_nametag_color%`     | MiniMessage color tag (e.g. `<red>`) based on match team or lobby nametag                          |
| `%rel_zpp_nametag_color%` | Relational version of `%zpp_nametag_color%` (PlaceholderAPI `rel_` prefix); uses the second player |

## Notes

* Group `name`, `prefix` and `suffix` return MiniMessage text (e.g. `<red>Premium`), not plain text.
* Ladder and FFA arena names that contain `_` do not work in placeholders, because the placeholder is split on `_`.
* Ranked placeholders (`_r` win/loss and `elo_ladder`) have no value for unranked ladders.
* Division placeholders have no value when the player has no division.
* FFA placeholders have no value unless the FFA arena is open.
* `lb_*` placeholders have no value when that leaderboard position is empty. Positions are `1` to `10`.
* When a placeholder has no value, PlaceholderAPI leaves the placeholder text unchanged.
