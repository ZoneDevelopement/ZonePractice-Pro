import { joinBot, inArena, inLobby, quitAll } from '../lib/bot.js';
import { sleep, waitFor } from '../lib/util.js';

export default {
  name: 'disconnect mid-match: opponent returns to lobby',
  async run() {
    const a = await joinBot('E2EQuitA');
    const b = await joinBot('E2EQuitB');
    try {
      await sleep(2000);
      a.chat('/unranked Sword');
      b.chat('/unranked Sword');
      await waitFor(() => inArena(a) && inArena(b), 30000, 'both bots in the arena');
      await sleep(6000);
      b.quit();
      await waitFor(() => inLobby(a), 30000, 'remaining bot back in the lobby');
    } finally {
      quitAll(a, b);
    }
  },
};
