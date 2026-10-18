import { joinBot, inArena, inLobby, fightUntilDeath, quitAll } from '../lib/bot.js';
import { sleep, waitFor } from '../lib/util.js';

export default {
  name: 'spectate: a third bot watches a match and returns after it',
  async run() {
    const a = await joinBot('E2ESpA');
    const b = await joinBot('E2ESpB');
    const c = await joinBot('E2ESpC');
    try {
      await sleep(2000);
      a.chat('/unranked Sword');
      b.chat('/unranked Sword');
      await waitFor(() => inArena(a) && inArena(b), 30000, 'both fighters in the arena');
      await sleep(4000);
      c.chat('/spectate E2ESpA');
      await waitFor(() => inArena(c), 15000, 'spectator in the arena');
      await sleep(2000);
      await fightUntilDeath(a, b, 90000);
      await waitFor(() => inLobby(c), 40000, 'spectator back in the lobby after the match');
    } finally {
      quitAll(a, b, c);
    }
  },
};
