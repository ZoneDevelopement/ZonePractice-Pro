# Permissions

Complete permission reference. Most nodes are registered in `plugin.yml`. Group, cosmetic, and event-type nodes are registered at runtime and are listed here too.

## Groups

Groups are defined in `groups.yml`. Each group has the permission `zpp.group.<name>`, where `<name>` is the group key in lowercase (for example `zpp.group.premium`).

* A player gets the highest-weight group whose `zpp.group.<name>` they have.
* Players with no group permission get the lowest-weight group automatically. You do not need `zpp.group.default`.
* Ops always get the highest-weight group.
* A group sets the daily ranked and unranked limits, event starts per day, party broadcasts per day, party member limit, custom kit counts, and the chat, nametag, and sidebar formats.
* Daily limits reset every day at 23:59:59 server time.
* The shipped `DEFAULT` group has `EVENT-START-PER-DAY: 0` and `PARTY-BROADCAST-PER-DAY: 0`. Players in that group cannot start events or broadcast parties until you raise these values in `groups.yml`.

| Permission         | Default | Description                                                        |
| ------------------ | ------- | ------------------------------------------------------------------ |
| `zpp.group.<name>` |         | Put the player in the group `<name>` from `groups.yml` (lowercase) |

## Default for players

A permission with a blank default is op only. Players need it granted.

These are true by default, so players have them without a grant:

* `zpp.settings.open`, `zpp.spectate`, `zpp.statistics`, `zpp.divisions.view`, `zpp.ignorequeue`, `zpp.event.join`, `zpp.playerkit.queue.use`, `zpp.nick.use`

Common nodes to grant to regular players:

* `zpp.duel`, plus `zpp.duel.selectarena` and `zpp.duel.selectrounds` if you want them
* `zpp.party.*` nodes, including `zpp.party.create`
* `zpp.cosmetics.main`, plus any cosmetic nodes you want players to use
* `zpp.matchhistory` (op by default)
* `zpp.playerkit.share` and `zpp.playerkit.copy`
* `zpp.settings.*` toggles (for example `zpp.settings.duelrequest`)
* `zpp.spectate.*` extras (`zpp.spectate.vanish`, `zpp.spectate.menu`, `zpp.spectate.random`, `zpp.spectate.targets`)
* `zpp.statistics.other`
* `zpp.queue.multi`

## What wildcards include

These lists come from the `children` in `plugin.yml`. A wildcard grants the children listed here, and their children too (for example, `zpp.admin` grants `zpp.ladder.stop` through `zpp.setup`).

* `zpp.admin` (op): `zpp.setup`, `zpp.staff`, `zpp.practice.*`, `zpp.event.*`, `zpp.settings.*`, `zpp.admin.scoreboard`, `zpp.update.notify`.
* `zpp.setup`: `zpp.ladder.freeze`, `zpp.arena.freeze`, `zpp.ladder.stop`, `zpp.arena.stop`.
* `zpp.practice.*`: `zpp.practice.lobby`, `arenas`, `info` (with `.teleport`, `.cancel`, `.resetstats`), `elo.default`, `elo.specific`, `ranked.default`, `ranked.add`, `ranked.ban`, `ranked.unban`, `unranked.default`, `unranked.add`, `exp.reset`, `exp.add`, `exp.set`, `rename`, `preset`, `reset`, `reload`, `nametag.set`, `nametag.reset`, `nametag.name.others`.
* `zpp.staff`: `zpp.staffmode`, `.fly`, `.forceend`, `.stop`, `.see`, `.chat`, `zpp.bypass.privatemessage`, `zpp.bypass.spectate`.
* `zpp.settings.*`: the settings toggles below, including `zpp.settings.fly`. It does **not** include `zpp.bypass.cooldown`.
* `zpp.event.*`: `zpp.event.host.all` (which includes `zpp.event.host`), `zpp.event.join`, `zpp.event.stop.collecting`, `zpp.event.stop.live`.

## Admin and setup

| Permission             | Default | Description                                                                                                                                                                         |
| ---------------------- | ------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `zpp.admin`            | op      | Wildcard for setup, staff, practice, event, settings, scoreboard, and update notify (see above)                                                                                     |
| `zpp.admin.scoreboard` |         | Show the `ADMIN-EXTENSION` lines on the sidebar (`sidebar.yml`)                                                                                                                     |
| `zpp.setup`            | op      | Setup everything, plus ladder and arena freeze and stop. Also used by `/setup`, `/practice goldenhead`, `/practice teleport`, `/practice hologram`, and the `/event` setup commands |
| `zpp.update.notify`    | op      | Receive in-game notifications on new releases                                                                                                                                       |

## Practice command family

Each `/practice` subcommand is gated by the node listed here. `ranked`, `unranked`, and `exp` use the sub-nodes in "Match limits and progression" instead. `goldenhead`, `teleport`, and `hologram` use `zpp.setup`.

| Permission                         | Default | Description                                                        |
| ---------------------------------- | ------- | ------------------------------------------------------------------ |
| `zpp.practice.lobby`               |         | Use `/practice lobby`, `lobby set`, and `lobby load`               |
| `zpp.practice.arenas`              |         | Teleport to arenas world                                           |
| `zpp.practice.info`                |         | View `/practice info <player>`                                     |
| `zpp.practice.info.teleport`       |         | Teleport to player's activities                                    |
| `zpp.practice.info.cancel`         |         | Cancel player's activities                                         |
| `zpp.practice.info.resetstats`     |         | Reset player's statistics                                          |
| `zpp.practice.elo.default`         |         | Use `/practice elo reset`                                          |
| `zpp.practice.elo.specific`        |         | Use `/practice elo set`                                            |
| `zpp.practice.rename`              |         | Use `/practice rename`                                             |
| `zpp.practice.preset`              |         | Use `/practice preset add`                                         |
| `zpp.practice.reload`              |         | Reload config files                                                |
| `zpp.practice.reset`               |         | Fully reset a player                                               |
| `zpp.practice.nametag.set`         |         | Set player's nametag (`prefix`, `suffix`, `name`)                  |
| `zpp.practice.nametag.reset`       |         | Reset player's nametag                                             |
| `zpp.practice.nametag.name.others` | op      | Change other players' name format through `/practice nametag name` |

## Staff

| Permission               | Description                                                                                                         |
| ------------------------ | ------------------------------------------------------------------------------------------------------------------- |
| `zpp.staff`              | Wildcard: `/staff enable`, staffmode, fly, forceend, stop, see, chat, and the private message and spectate bypasses |
| `zpp.staffmode`          | Staff mode commands such as `/staff vanish` and `/staff help`                                                       |
| `zpp.staffmode.fly`      | Fly in lobby                                                                                                        |
| `zpp.staffmode.forceend` | Use `/staff forceend`: force end matches and freeze players                                                         |
| `zpp.staffmode.stop`     | Use `/staff stop`: remove a player from their match or event                                                        |
| `zpp.staffmode.chat`     | Use staff chat                                                                                                      |
| `zpp.staffmode.see`      | See hiding staff members                                                                                            |
| `zpp.autosave.alert`     | Receive auto save alerts                                                                                            |

## Core player permissions

| Permission             | Default | Description                                                                                                                                                 |
| ---------------------- | ------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `zpp.duel`             |         | Use `/duel`                                                                                                                                                 |
| `zpp.spectate`         | true    | Spectate matches                                                                                                                                            |
| `zpp.spectate.vanish`  |         | Toggle vanish when spectating                                                                                                                               |
| `zpp.spectate.menu`    |         | Use spectator menu                                                                                                                                          |
| `zpp.spectate.random`  |         | Spectate random match                                                                                                                                       |
| `zpp.spectate.targets` |         | Open the fighter list and teleport to a single fighter while spectating                                                                                     |
| `zpp.statistics`       | true    | View own statistics                                                                                                                                         |
| `zpp.statistics.other` |         | View other players' statistics                                                                                                                              |
| `zpp.divisions.view`   | true    | Open divisions GUI                                                                                                                                          |
| `zpp.ignorequeue`      | true    | Ignore a player in unranked queue                                                                                                                           |
| `zpp.queue.multi`      |         | Queue for multiple ladders at once. The node name is set by `QUEUE.MULTI.PERMISSION` in `config.yml`, and the feature is on or off by `QUEUE.MULTI.ENABLED` |

## Duel modifiers

| Permission                | Description                  |
| ------------------------- | ---------------------------- |
| `zpp.duel.selectarena`    | Choose arena for duel        |
| `zpp.duel.selectrounds`   | Choose rounds for duel       |
| `zpp.duel.infiniteinvite` | No limit on duel invitations |

## Party permissions

| Permission                 | Description                                                                           |
| -------------------------- | ------------------------------------------------------------------------------------- |
| `zpp.party.create`         | Create a party                                                                        |
| `zpp.party.view`           | Open the public parties GUI with `/party public`                                      |
| `zpp.party.joinpublic`     | Join a public party without an invite (public parties GUI, lobby item, `/party join`) |
| `zpp.party.selectarena`    | Choose arena for party                                                                |
| `zpp.party.selectrounds`   | Choose rounds for party                                                               |
| `zpp.party.infiniteinvite` | No limit on party invitations                                                         |
| `zpp.party.info.others`    | View other parties                                                                    |
| `zpp.party.changelimit`    | Change party player limit                                                             |
| `zpp.party.public`         | Set party to public                                                                   |
| `zpp.party.broadcast`      | Broadcast public party                                                                |
| `zpp.party.allinvite`      | Invite all online players                                                             |
| `zpp.party.partychat`      | Toggle party chat                                                                     |
| `zpp.party.duelrequest`    | Toggle party duel requests                                                            |

## Settings permissions

| Permission                      | Default | Description                                                                                       |
| ------------------------------- | ------- | ------------------------------------------------------------------------------------------------- |
| `zpp.settings.*`                |         | Opens + all settings toggles, including `zpp.settings.fly` (does not grant `zpp.bypass.cooldown`) |
| `zpp.settings.open`             | true    | Open settings GUI                                                                                 |
| `zpp.settings.duelrequest`      |         | Toggle duel requests                                                                              |
| `zpp.settings.autoqueue`        |         | Toggle auto-queue after a match ends                                                              |
| `zpp.settings.scoreboard`       |         | Toggle scoreboard                                                                                 |
| `zpp.settings.privatemessage`   |         | Toggle private messages                                                                           |
| `zpp.settings.partyinvite`      |         | Toggle party invites                                                                              |
| `zpp.settings.playerhide`       |         | Toggle player hider                                                                               |
| `zpp.settings.allowspectate`    |         | Toggle spectators                                                                                 |
| `zpp.settings.worldtime`        |         | Change world time                                                                                 |
| `zpp.settings.prefixvisibility` |         | Change prefix/suffix visibility                                                                   |
| `zpp.settings.fly`              |         | Toggle fly in lobby                                                                               |

## Event permissions

| Permission                  | Description                                                                                                                                                                                                                                         |
| --------------------------- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `zpp.event.*`               | Wildcard: host all, join, stop collecting, stop live                                                                                                                                                                                                |
| `zpp.event.host`            | Open event host GUI. Needed to host any event                                                                                                                                                                                                       |
| `zpp.event.host.all`        | Host all event types (includes `zpp.event.host`)                                                                                                                                                                                                    |
| `zpp.event.host.<type>`     | Host one event type. `<type>` is `lms`, `oitc`, `tnttag`, `brackets`, `sumo`, `splegg`, or `juggernaut`. Needs `zpp.event.host` plus this node or `zpp.event.host.all`. The player also needs event starts left for the day (`EVENT-START-PER-DAY`) |
| `zpp.event.join`            | Join events (default: true)                                                                                                                                                                                                                         |
| `zpp.event.stop.collecting` | Stop events while players are still joining                                                                                                                                                                                                         |
| `zpp.event.stop.live`       | Stop ongoing events                                                                                                                                                                                                                                 |

## Match limits and progression

| Permission                      | Description                                                      |
| ------------------------------- | ---------------------------------------------------------------- |
| `zpp.practice.unranked.default` | Reset player's daily unranked limit (`/practice unranked reset`) |
| `zpp.practice.unranked.add`     | Add extra unranked matches (`/practice unranked add`)            |
| `zpp.practice.ranked.default`   | Reset player's daily ranked limit (`/practice ranked reset`)     |
| `zpp.practice.ranked.add`       | Add extra ranked matches (`/practice ranked add`)                |
| `zpp.practice.ranked.ban`       | Ban player from ranked (`/practice ranked ban`)                  |
| `zpp.practice.ranked.unban`     | Unban player from ranked (`/practice ranked unban`)              |
| `zpp.practice.exp.reset`        | Reset player experience (`/practice exp reset`)                  |
| `zpp.practice.exp.add`          | Add experience (`/practice exp add`)                             |
| `zpp.practice.exp.set`          | Set experience (`/practice exp set`)                             |

## Ladder/arena freeze and stop

| Permission          | Description             |
| ------------------- | ----------------------- |
| `zpp.ladder.freeze` | Freeze ladders          |
| `zpp.ladder.stop`   | Stop all ladder matches |
| `zpp.arena.freeze`  | Freeze arenas           |
| `zpp.arena.stop`    | Stop all arena matches  |

## Custom kit permissions

| Permission                 | Default | Description                                    |
| -------------------------- | ------- | ---------------------------------------------- |
| `zpp.playerkit.share`      |         | Share custom kit with others                   |
| `zpp.playerkit.copy`       |         | Copy custom kit from others (`/copykit`)       |
| `zpp.playerkit.queue.host` |         | Host a custom kit queue (`/customqueue host`)  |
| `zpp.playerkit.queue.use`  | true    | Use custom kit queue commands (`/customqueue`) |

Custom kit counts are not permissions. They come from the group in `groups.yml`:

* `CUSTOM-KIT` (0-5): number of custom kit slots in the kit selector. `0` turns off custom kit editing (`/editor` only opens the ladder selector) and `/copykit`.
* `MODIFIABLE-KIT-PER-LADDER` (0-4): how many kits (kit 1 to 4) a player can save per ladder.

## Cosmetics permissions

| Permission                               | Default | Description                                                          |
| ---------------------------------------- | ------- | -------------------------------------------------------------------- |
| `zpp.cosmetics.main`                     |         | Open cosmetics GUI                                                   |
| `zpp.cosmetics.armortrim.base.*`         |         | All armor base tiers                                                 |
| `zpp.cosmetics.armortrim.base.leather`   |         | Leather tier                                                         |
| `zpp.cosmetics.armortrim.base.gold`      |         | Gold tier                                                            |
| `zpp.cosmetics.armortrim.base.iron`      |         | Iron tier                                                            |
| `zpp.cosmetics.armortrim.base.diamond`   |         | Diamond tier                                                         |
| `zpp.cosmetics.armortrim.base.netherite` |         | Netherite tier                                                       |
| `zpp.cosmetics.armortrim.apply-global`   |         | Copy trim to all armor types                                         |
| `zpp.cosmetics.armortrim.pattern.<id>`   | op      | Use armor trim pattern `<id>` (one per trim pattern on the server)   |
| `zpp.cosmetics.armortrim.pattern.*`      | op      | Use all armor trim patterns                                          |
| `zpp.cosmetics.armortrim.material.<id>`  | op      | Use armor trim material `<id>` (one per trim material on the server) |
| `zpp.cosmetics.armortrim.material.*`     | op      | Use all armor trim materials                                         |
| `zpp.cosmetics.lobby.*`                  |         | All lobby movement cosmetics                                         |
| `zpp.cosmetics.lobby.none`               |         | No cosmetic                                                          |
| `zpp.cosmetics.lobby.wind_charge`        |         | Wind charge cosmetic                                                 |
| `zpp.cosmetics.lobby.trident`            |         | Trident cosmetic                                                     |
| `zpp.cosmetics.lobby.spear`              |         | Spear cosmetic                                                       |
| `zpp.cosmetics.lobby.elytra`             |         | Elytra cosmetic: elytra and refilling rockets                        |
| `zpp.cosmetics.shield.use`               | op      | Use shield cosmetics                                                 |
| `zpp.cosmetics.shield.*`                 | op      | All shield cosmetic permissions                                      |
| `zpp.cosmetics.shield.layouts.<n>`       | op      | Use up to `<n>` shield layouts. Without these, players get 1 layout  |
| `zpp.cosmetics.shield.layouts.*`         | op      | Up to 21 shield layouts                                              |
| `zpp.cosmetics.shield.layouts.unlimited` | op      | Up to 21 shield layouts                                              |
| `zpp.cosmetics.deatheffect.<id>`         | op      | Use death effect `<id>`                                              |
| `zpp.cosmetics.deatheffect.*`            | op      | Use all death effects                                                |
| `zpp.cosmetics.preset.*`                 | op      | All armor trim and shield presets                                    |
| `zpp.cosmetics.preset.trim.<id>`         | op      | Armor trim preset `<id>` from `cosmetic-presets.yml`                 |
| `zpp.cosmetics.preset.shield.<id>`       | op      | Shield preset `<id>` from `cosmetic-presets.yml`                     |

> Note: Nodes marked `op` above are created at runtime and default to op only. Trim pattern and material nodes come from the server's registry, so the list depends on the Minecraft version.

## Name format and match history

| Permission                | Default | Description                             |
| ------------------------- | ------- | --------------------------------------- |
| `zpp.nick.use`            | true    | Use `/nick` command                     |
| `zpp.nick.others`         | op      | Set another player's display name       |
| `zpp.nick.different-name` | op      | Use a different visible username        |
| `zpp.nick.reset.others`   | op      | Reset another player's display name     |
| `zpp.matchhistory`        | op      | Access `/matchhistory` (last 5 matches) |

## Bypass permissions

| Permission                         | Description                                       |
| ---------------------------------- | ------------------------------------------------- |
| `zpp.bypass.privatemessage`        | Send PMs to players who disabled them             |
| `zpp.bypass.ranked.requirements`   | Skip the minimum division check for ranked queues |
| `zpp.bypass.cooldown`              | Bypass spectate vanish, lobby vanish cooldowns    |
| `zpp.bypass.unranked.limit`        | Bypass daily unranked limit                       |
| `zpp.bypass.ranked.limit`          | Bypass daily ranked limit                         |
| `zpp.bypass.party.broadcast.limit` | Bypass daily party broadcast limit                |
| `zpp.bypass.forceend`              | Cannot be force ended by staff                    |
| `zpp.bypass.stop`                  | Cannot be removed from match/event by staff       |
| `zpp.bypass.nametag`               | Bypass nametag changes                            |
| `zpp.bypass.spectate`              | Spectate even when match is not viewable          |
