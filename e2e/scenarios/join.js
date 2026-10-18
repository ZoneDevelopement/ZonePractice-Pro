import assert from 'node:assert/strict';
import { joinBot, inLobby, quitAll } from '../lib/bot.js';
import { sleep, waitFor } from '../lib/util.js';

export default {
  name: 'join: lobby items and sidebar',
  async run() {
    const bot = await joinBot('E2EJoin');
    try {
      await waitFor(() => inLobby(bot), 10000, 'bot in lobby');
      await sleep(3000);
      assert.ok(bot.inventory.items().length > 0, 'lobby hotbar items given');
      assert.ok(bot.scoreboard.sidebar, 'sidebar shown');
    } finally {
      quitAll(bot);
    }
  },
};
