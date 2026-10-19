# Commands

This page documents all current commands, aliases, and major subcommands.

## Core commands

| Command     | Aliases                                     | Description                                             | Permission       |
| ----------- | ------------------------------------------- | ------------------------------------------------------- | ---------------- |
| `/setup`    |                                             | Open setup manager GUI, or use a subcommand (see below) | `zpp.setup`      |
| `/practice` | `prac`, `zonepractice`, `zoneprac`, `zonep` | Main utility/admin command family                       | subcommand-based |
| `/arena`    |                                             | Arena management                                        | subcommand-based |
| `/ladder`   |                                             | Ladder management                                       | subcommand-based |
| `/event`    | `e`                                         | Event setup/host/join/stop                              | subcommand-based |
| `/staff`    | `staffmode`                                 | Staff tools (enable/vanish/chat/stop/forceend)          | mixed            |
| `/settings` |                                             | Player settings GUI                                     | default          |

## Player queue and match commands

| Command                              | Aliases                    | Description                                                                                                                                                                                                           | Permission                |
| ------------------------------------ | -------------------------- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ------------------------- |
| `/unranked [ladder]`                 |                            | Open unranked queue GUI, or queue for a ladder directly. Checks the daily unranked limit unless the player has `zpp.bypass.unranked.limit`                                                                            | default                   |
| `/ranked [ladder]`                   |                            | Open ranked queue GUI, or queue for a ladder directly. Checks the minimum division unless the player has `zpp.bypass.ranked.requirements`, and the daily ranked limit unless the player has `zpp.bypass.ranked.limit` | default                   |
| `/queue [unranked\|ranked] [ladder]` |                            | Open the unranked (default) or ranked queue GUI, or join a ladder's queue                                                                                                                                             | default                   |
| `/duel <player>`                     |                            | Send duel request                                                                                                                                                                                                     | `zpp.duel`                |
| `/accept`                            |                            | Accept duel/party requests                                                                                                                                                                                            | default                   |
| `/party`                             | `p`                        | Party management (create, invite, kick, disband, etc.)                                                                                                                                                                | mixed                     |
| `/ffa`                               |                            | FFA join/leave/kit/spectate/list (see subcommands below)                                                                                                                                                              | default                   |
| `/spectate <player>`                 | `spec`                     | Spectate a match                                                                                                                                                                                                      | `zpp.spectate`            |
| `/preview <ladder>`                  |                            | Preview ladder kit                                                                                                                                                                                                    | default                   |
| `/customqueue`                       | `cqueue`, `customkitqueue` | Custom kit queue (open, join, host, leave)                                                                                                                                                                            | `zpp.playerkit.queue.use` |

## Player progression and utility commands

| Command                         | Aliases              | Description                                                                                                                     | Permission                         |
| ------------------------------- | -------------------- | ------------------------------------------------------------------------------------------------------------------------------- | ---------------------------------- |
| `/statistics [player]`          | `stat`, `stats`      | View player statistics. Viewing another player needs `zpp.statistics.other`. During a match, FFA or event only with `zpp.admin` | `zpp.statistics`                   |
| `/divisions`                    |                      | Open division progression GUI. During a match, FFA or event only with `zpp.admin`                                               | `zpp.divisions.view`               |
| `/editor`                       | `kiteditor`          | Open kit editor selector                                                                                                        | default                            |
| `/copykit <code>`               |                      | Copy a shared custom kit                                                                                                        | `zpp.playerkit.copy`               |
| `/matchhistory [player]`        | `mh`, `matchhist`    | View your last 5 matches, or another player's                                                                                   | `zpp.matchhistory` (op by default) |
| `/matchinv <id> <uuid> <round>` |                      | View match inventory snapshot                                                                                                   | default                            |
| `/ignorequeue <player>`         |                      | Toggle queue ignore                                                                                                             | `zpp.ignorequeue`                  |
| `/cosmetics`                    | `cosmetc`, `csmetic` | Open cosmetics GUI                                                                                                              | `zpp.cosmetics.main`               |
| `/nick`                         | `nickname`           | Set/reset formatted display name                                                                                                | `zpp.nick.use`                     |

## Runtime-registered commands

These are registered only when enabled in `config.yml`:

* `/message` (`/msg`, `/m`, `/tell`, `/whisper`, `/w`) — private messaging (requires `CHAT.PRIVATE-CHAT-ENABLED: true`)
* `/reply` (`/re`, `/r`) — reply to last private message
* `/leave` — leave current match (requires `MATCH-SETTINGS.LEAVE-COMMAND.ENABLED: true`). By default, ranked duels cannot be left (`MATCH-SETTINGS.LEAVE-COMMAND.WEIGHT-CLASS.RANKED: false`). Unranked duels follow `WEIGHT-CLASS.UNRANKED`, which is `true` by default.

## Important `/setup` subcommands

| Subcommand    | Description                                             |
| ------------- | ------------------------------------------------------- |
| (no argument) | Open the setup hub GUI                                  |
| `arena`       | Open the arena setup GUI                                |
| `ladder`      | Open the ladder setup GUI                               |
| `hologram`    | Open the hologram setup GUI (list and manage holograms) |
| `event`       | Open the event setup GUI                                |
| `server`      | Open the server setup GUI                               |
| `on`          | Turn on setup mode (creative mode and flying)           |
| `off`         | Turn off setup mode and restore the lobby inventory     |

## Important `/practice` subcommands

| Subcommand                                                       | Description                                                                                            |
| ---------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------ |
| `lobby`                                                          | Teleport to the lobby                                                                                  |
| `lobby set`                                                      | Set the lobby spawn location. Refused in the `arenas` and `arenas_copy` worlds                         |
| `lobby load`                                                     | Load lobby inventory items                                                                             |
| `arenas`                                                         | Teleport to arenas world                                                                               |
| `teleport <world>`                                               | Teleport to a world (`zpp.setup`)                                                                      |
| `goldenhead [1-64]`                                              | Give yourself Golden Head items. Default is 1 (`zpp.setup`)                                            |
| `rename <name>`                                                  | Rename held item                                                                                       |
| `preset add`                                                     | Save the held renamed shield, or your worn armor trims, as a cosmetic preset in `cosmetic-presets.yml` |
| `info <player>`                                                  | View player info GUI                                                                                   |
| `elo reset <player> <ladder\|*>`                                 | Reset a player's elo on a ladder (or `*` for all)                                                      |
| `elo set <player> <ladder\|*> <number>`                          | Set a player's elo on a ladder                                                                         |
| `ranked reset <player>`                                          | Reset daily ranked match limit                                                                         |
| `ranked add <player> <number>`                                   | Add extra ranked matches                                                                               |
| `ranked ban <player> [reason...]`                                | Ban a player from ranked                                                                               |
| `ranked unban <player>`                                          | Unban a player from ranked                                                                             |
| `unranked reset <player>`                                        | Reset daily unranked limit                                                                             |
| `unranked add <player> <number>`                                 | Add extra unranked matches                                                                             |
| `exp reset <player>`                                             | Reset experience to 0                                                                                  |
| `exp add <player> <number>`                                      | Add experience                                                                                         |
| `exp set <player> <number>`                                      | Set experience to a value                                                                              |
| `reset <player>`                                                 | Fully reset a player                                                                                   |
| `nametag prefix <player> <prefix...>`                            | Set a player's nametag prefix                                                                          |
| `nametag suffix <player> <suffix...>`                            | Set a player's nametag suffix                                                                          |
| `nametag name <player> <name...>`                                | Set a player's display name format                                                                     |
| `nametag reset <player>`                                         | Reset all nametag changes                                                                              |
| `hologram create <name> <global\|ladder_static\|ladder_dynamic>` | Create a hologram (`zpp.setup`)                                                                        |
| `hologram teleport <name>`                                       | Move hologram to your position (`zpp.setup`)                                                           |
| `reload`                                                         | Reload configuration files                                                                             |

Each subcommand needs its matching permission: a `zpp.practice.*` node, or `zpp.setup` where marked. See [Permissions](permissions.md).

The console can run only these: `elo`, `ranked`, `unranked`, `exp`, `reset`, `nametag`, `reload`.

## Important `/arena` subcommands

| Subcommand                           | Description                                                                                                          |
| ------------------------------------ | -------------------------------------------------------------------------------------------------------------------- |
| `create <name>`                      | Create a new arena                                                                                                   |
| `setup <arena>`                      | Enter setup wand mode                                                                                                |
| `set icon <arena>`                   | Set arena icon from held item                                                                                        |
| `set portalprot <arena> <radius>`    | Protect portal area (blocks placing/breaking/liquids near portal on Portal-type maps)                                |
| `set sidebuildlimit <arena> <value>` | Set side build limit                                                                                                 |
| `set partyffaspawn <arena>`          | Get the setup wand in Party FFA spawn mode (right-click a block: add a spawn point, left-click: remove the last one) |
| `enable <arena>`                     | Enable an arena (make it available for matches)                                                                      |
| `disable <arena>`                    | Disable an arena                                                                                                     |
| `freeze <arena>`                     | Freeze an arena (no new matches, ongoing ones finish)                                                                |
| `stop <arena>`                       | Stop all matches in an arena                                                                                         |
| `teleport <arena>`                   | Teleport to an arena                                                                                                 |
| `info <arena>`                       | View arena info                                                                                                      |
| `delete <arena>`                     | Delete an arena                                                                                                      |

## Important `/ladder` subcommands

| Subcommand               | Description                                  |
| ------------------------ | -------------------------------------------- |
| `create <name>`          | Create a new ladder                          |
| `set icon <ladder>`      | Set ladder icon from held item               |
| `set inventory <ladder>` | Record held inventory as ladder kit          |
| `set effect <ladder>`    | Record held potion effects as ladder effects |
| `freeze <ladder>`        | Freeze a ladder (no new matches)             |
| `stop <ladder>`          | Stop all matches using this ladder           |
| `info <ladder>`          | View ladder info                             |
| `delete <ladder>`        | Delete a ladder                              |

## Important `/event` subcommands

| Subcommand                | Description                                                                                                                                                                             |
| ------------------------- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `host`                    | Open event host GUI (`zpp.event.host`)                                                                                                                                                  |
| `join`                    | Join an event                                                                                                                                                                           |
| `stop [event_name]`       | Stop an event. Without a name, this works only when exactly one event exists. Needs `zpp.event.stop.collecting` (players are still joining) or `zpp.event.stop.live` (event is running) |
| `lms`                     | Event setup for LMS (`zpp.setup`). Use `enable`, `disable`, `help`, or `setkit`                                                                                                         |
| `oitc`                    | Event setup for OITC (`zpp.setup`). Use `enable` or `disable`                                                                                                                           |
| `tnttag`                  | Event setup for TNT Tag (`zpp.setup`). Use `enable` or `disable`                                                                                                                        |
| `brackets`                | Event setup for Brackets (`zpp.setup`). Use `enable`, `disable`, `help`, or `setkit`                                                                                                    |
| `sumo`                    | Event setup for Sumo (`zpp.setup`). Use `enable`, `disable`, `help`, or `setkit`                                                                                                        |
| `splegg`                  | Event setup for Splegg (`zpp.setup`). Use `enable` or `disable`                                                                                                                         |
| `juggernaut` (alias `jn`) | Event setup for Juggernaut (`zpp.setup`). Use `enable`, `disable`, `help`, or `setkit juggernaut` / `setkit players`                                                                    |

Event setup commands cannot be used while the event is running. `setkit` only works while the event is disabled.

## Important `/ffa` subcommands

| Subcommand                        | Description                                                                                                                  |
| --------------------------------- | ---------------------------------------------------------------------------------------------------------------------------- |
| (no argument)                     | Same as `join`: open the FFA arena selector                                                                                  |
| `join [arena]`                    | Join the given FFA arena (opens its kit selector if it has more than one kit); without an arena, open the FFA arena selector |
| `leave`                           | Leave current FFA arena                                                                                                      |
| `kit`                             | Open the FFA kit selector to switch kits (blocked while in combat, and during `FFA.KIT-SWITCH-COOLDOWN`)                     |
| `spectate <arena>` (alias `spec`) | Spectate an FFA arena                                                                                                        |
| `list`                            | List open FFA arenas and how many players are in each                                                                        |

## Important `/party` subcommands

| Subcommand        | Description                                                                                                                                                                 |
| ----------------- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `create`          | Create a party                                                                                                                                                              |
| `invite <player>` | Invite a player                                                                                                                                                             |
| `accept <player>` | Accept party invite                                                                                                                                                         |
| `join <player>`   | Join a player's party. Works like `accept`: uses an invite, or joins directly if the party is public. Joining a public party without an invite needs `zpp.party.joinpublic` |
| `chat [message]`  | Toggle party chat, or send one message to party chat                                                                                                                        |
| `kick <player>`   | Kick a member                                                                                                                                                               |
| `leader <player>` | Give party leadership to an online member (leader only)                                                                                                                     |
| `public`          | Open the public parties GUI (`zpp.party.view`)                                                                                                                              |
| `leave`           | Leave current party                                                                                                                                                         |
| `disband`         | Disband the party                                                                                                                                                           |
| `info [player]`   | View party info                                                                                                                                                             |
| `help`            | View party command help                                                                                                                                                     |

## Important `/staff` subcommands

| Subcommand          | Description                                                   |
| ------------------- | ------------------------------------------------------------- |
| `enable`            | Enable staff mode                                             |
| `chat`              | Toggle staff chat                                             |
| `follow <player>`   | Currently not implemented (returns a "not a feature" message) |
| `vanish`            | Toggle vanish                                                 |
| `help`              | View staff command help                                       |
| `stop <player>`     | Stop a player's match (`zpp.staffmode.stop`)                  |
| `forceend <player>` | Force end a match                                             |

## Important `/customqueue` subcommands

Lobby only. You cannot use it in staff mode or while in a party.

| Subcommand               | Description                                                                     |
| ------------------------ | ------------------------------------------------------------------------------- |
| `open` (alias `gui`)     | Open custom kit queue GUI. This is also the default when no subcommand is given |
| `join` (alias `search`)  | Search for a hosted custom kit queue to join. Takes no argument                 |
| `host <kit name>`        | Host a queue for one of your custom kits. Needs `zpp.playerkit.queue.host`      |
| `leave` (alias `cancel`) | Leave or cancel your custom kit queue search or hosted queue                    |

## Important `/nick` subcommands

| Subcommand            | Description                                  |
| --------------------- | -------------------------------------------- |
| `<template>`          | Set own display name with MiniMessage format |
| `<player> <template>` | Set another player's display name            |
| `reset [player]`      | Reset display name to original               |
