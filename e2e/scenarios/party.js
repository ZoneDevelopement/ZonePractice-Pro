import { joinBot, waitForChat, quitAll } from '../lib/bot.js';
import { sleep } from '../lib/util.js';

export default {
  name: 'party: create, invite, accept, disband',
  async run() {
    const a = await joinBot('E2EPaA');
    const b = await joinBot('E2EPaB');
    try {
      await sleep(2000);
      a.chat('/party create');
      await waitForChat(a, /You have created a party\./, 10000);
      a.chat('/party invite E2EPaB');
      await sleep(1000);
      b.chat('/party accept E2EPaA');
      await waitForChat(a, /E2EPaB joined the party\./, 10000);
      a.chat('/party disband');
      await waitForChat(b, /The party has been disbanded\./, 10000);
    } finally {
      quitAll(a, b);
    }
  },
};
