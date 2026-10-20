import assert from 'node:assert/strict';
import { joinBot, inArena, inLobby, fightUntilDeath, quitAll } from '../lib/bot.js';
import { sleep, waitFor } from '../lib/util.js';

export default {
  name: 'unranked: two bots queue, fight, return to lobby',
  async run() {
    const a = await joinBot('E2EUnA');
    const b = await joinBot('E2EUnB');
    try {
      await sleep(2000);
      a.chat('/unranked Sword');
      b.chat('/unranked Sword');
      await waitFor(() => inArena(a) && inArena(b), 30000, 'both bots in the arena');
      await sleep(6000);
      await fightUntilDeath(a, b, 60000);
      await waitFor(() => inLobby(a) && inLobby(b), 30000, 'both bots back in the lobby');
      assert.ok(a.chatLog.some((m) => /Winner: E2EUnA/.test(m)), 'match result names the winner');
    } finally {
      quitAll(a, b);
    }
  },
};
