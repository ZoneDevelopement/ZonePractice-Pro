import assert from 'node:assert/strict';
import { joinBot, clickItem, inArena, inLobby, fightUntilDeath, quitAll } from '../lib/bot.js';
import { sleep, waitFor } from '../lib/util.js';

const heard = (bot, text) => bot.chatLog.some((m) => m.includes(text));

export default {
  name: 'spectate: a third bot watches a match, chats to a fighter who allows it and returns after it',
  async run() {
    const a = await joinBot('E2ESpA');
    const b = await joinBot('E2ESpB');
    const c = await joinBot('E2ESpC');
    let waypoints = [];
    a._client.on('tracked_waypoint', (packet) => packet.operation === 'track' && waypoints.push(packet.waypoint.uuid));
    try {
      await sleep(2000);
      // Only A turns on Spectator Messages.
      a.chat('/settings');
      await clickItem(a, 'writable_book');
      await sleep(500);
      a.closeWindow(a.currentWindow);
      waypoints = [];
      a.chat('/unranked Sword');
      b.chat('/unranked Sword');
      await waitFor(() => inArena(a) && inArena(b), 30000, 'both fighters in the arena');
      await sleep(4000);
      assert.ok(waypoints.includes(b.player.uuid), 'the arena has the locator bar on, so A gets the waypoint of B');
      c.chat('/spectate E2ESpA');
      await waitFor(() => inArena(c), 15000, 'spectator in the arena');
      await sleep(2000);
      c.chat('hello from the spectator');
      await waitFor(() => heard(a, 'hello from the spectator'), 5000, 'A sees the message of the spectator');
      await sleep(500);
      assert.ok(!heard(b, 'hello from the spectator'), 'B did not turn on Spectator Messages');
      await fightUntilDeath(a, b, 90000);
      await waitFor(() => inLobby(c), 40000, 'spectator back in the lobby after the match');
    } finally {
      quitAll(a, b, c);
    }
  },
};
