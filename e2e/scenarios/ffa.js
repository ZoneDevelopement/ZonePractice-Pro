import { joinBot, waitForChat, inArena, inLobby, fightUntilDeath, quitAll } from '../lib/bot.js';
import { sleep, waitFor } from '../lib/util.js';

export default {
  name: 'ffa: join, kill, victim stays, leave',
  async run() {
    const a = await joinBot('E2EFfaA');
    const b = await joinBot('E2EFfaB');
    try {
      await sleep(2000);
      a.chat('/ffa join E2EFfa');
      b.chat('/ffa join E2EFfa');
      await waitFor(() => inArena(a) && inArena(b), 20000, 'both bots in the FFA arena');
      await sleep(2000);
      await fightUntilDeath(a, b, 90000);
      await sleep(2000);
      await waitFor(() => inArena(b), 10000, 'victim respawned in the FFA');
      b.chat('/ffa leave');
      await waitFor(() => inLobby(b), 15000, 'victim back in the lobby after /ffa leave');
      await waitForChat(a, /E2EFfaB left the FFA\./, 1).catch(() => {});
    } finally {
      quitAll(a, b);
    }
  },
};
