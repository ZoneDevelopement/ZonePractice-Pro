import assert from 'node:assert/strict';
import { joinBot, inArena, inLobby, fightUntilDeath, quitAll } from '../lib/bot.js';
import { sleep, waitFor } from '../lib/util.js';

export default {
  name: 'ranked: two ops queue ranked, fight, return to lobby',
  async run() {
    const a = await joinBot('E2ERkA');
    const b = await joinBot('E2ERkB');
    try {
      await sleep(2000);
      a.chat('/ranked Sword');
      b.chat('/ranked Sword');
      await waitFor(() => inArena(a) && inArena(b), 30000, 'both bots in the arena');
      await sleep(6000);
      await fightUntilDeath(a, b, 90000);
      await waitFor(() => inLobby(a) && inLobby(b), 30000, 'both bots back in the lobby');
      assert.ok(a.chatLog.some((m) => /Winner: E2ERkA/.test(m)), 'match result names the winner');
    } finally {
      quitAll(a, b);
    }
  },
};
