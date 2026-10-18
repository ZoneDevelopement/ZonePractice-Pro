import { joinBot, clickItem, inLobby, quitAll } from '../lib/bot.js';
import { sleep, waitFor } from '../lib/util.js';

const inSumo = (bot) => bot.entity && bot.entity.position.x > 99 && bot.entity.position.x < 121 && bot.entity.position.y > 55;

export default {
  name: 'sumo event: host, join, knock off, back to lobby',
  async run() {
    const host = await joinBot('E2EEvH');
    const b = await joinBot('E2EEvB');
    try {
      await sleep(2000);
      host.chat('/event host');
      await clickItem(host, 'slime_ball');
      await sleep(2000);
      host.chat('/event join');
      b.chat('/event join');
      await waitFor(() => inSumo(host) && inSumo(b), 60000, 'both bots on the sumo platform');
      await sleep(5000);
      // Mineflayer does not apply server knockback to itself, so the loser walks into the water instead.
      await b.lookAt(b.entity.position.offset(0, 0, -10), true);
      b.setControlState('forward', true);
      try {
        await waitFor(() => inLobby(b) || inLobby(host), 30000, 'a bot left the platform and the event ended');
      } finally {
        b.clearControlStates();
      }
      await waitFor(() => inLobby(host) && inLobby(b), 60000, 'both bots back in the lobby after the event');
    } finally {
      quitAll(host, b);
    }
  },
};
