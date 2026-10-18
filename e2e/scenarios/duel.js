import assert from 'node:assert/strict';
import { joinBot, waitForChat, clickItem, inArena, inLobby, fightUntilDeath, quitAll } from '../lib/bot.js';
import { sleep, waitFor } from '../lib/util.js';

export default {
  name: 'duel: request through the GUIs, accept, fight',
  async run() {
    const a = await joinBot('E2EDuA');
    const b = await joinBot('E2EDuB');
    try {
      await sleep(2000);
      a.chat('/duel E2EDuB');
      await clickItem(a, 'diamond_sword');
      await clickItem(a, 'grass_block');
      await clickItem(a, 'emerald');
      await waitForChat(a, /Duel Request Sent!/, 10000);
      b.chat('/accept E2EDuA');
      await waitFor(() => inArena(a) && inArena(b), 30000, 'both bots in the arena');
      await sleep(6000);
      await fightUntilDeath(b, a, 90000);
      await waitFor(() => inLobby(a) && inLobby(b), 30000, 'both bots back in the lobby');
      assert.ok(b.chatLog.some((m) => /Winner: E2EDuB/.test(m)), 'match result names the winner');
    } finally {
      quitAll(a, b);
    }
  },
};
