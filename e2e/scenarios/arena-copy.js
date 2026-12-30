import { joinBot, waitForChat, clickItem, quitAll } from '../lib/bot.js';
import { sleep, waitFor } from '../lib/util.js';

// The first copy starts at -1000000 60 0; the source arena starts at 140 60 0.
const COPY_X = -1000000 - 140;
const chests = [
  { x: 142, state: 'facing=south,type=right', item: 'minecraft:gold_ingot' },
  { x: 143, state: 'facing=south,type=left', item: 'minecraft:emerald' },
];

async function clickSlot(bot, slot, title) {
  await waitFor(
    () => bot.currentWindow && JSON.stringify(bot.currentWindow.title).includes(title) && bot.currentWindow.slots[slot],
    10000,
    `${bot.username} window ${title}`,
  );
  await bot.clickWindow(slot, 0, 0);
}

export default {
  name: 'arena copy: double chest and its contents are copied',
  async run({ server }) {
    const bot = await joinBot('E2EOp');
    try {
      await sleep(2000);
      for (const { x, state, item } of chests)
        server.command(`execute in minecraft:arenas run setblock ${x} 61 2 minecraft:chest[${state}]{Items:[{Slot:0b,id:"${item}",count:3}]}`);

      bot.chat('/setup');
      await clickItem(bot, 'nether_star');
      await clickSlot(bot, 10, 'Arena Manager'); // E2EBuild, after E2EArena
      await clickSlot(bot, 14, 'E2EBuild');
      const generated = waitForChat(bot, /has been successfully generated/, 60000);
      await clickSlot(bot, 23, 'Copies');
      await generated;

      server.command(`execute in minecraft:arenas_copy run forceload add ${COPY_X + 142} 2`);
      await sleep(2000);
      for (const { x, state, item } of chests) {
        const at = `${x + COPY_X} 61 2`;
        const conditions = `if block ${at} minecraft:chest[${state}] if data block ${at} Items[{id:"${item}",count:3}]`;
        const result = server.waitForOutput(/Copied chest (ok|bad)/, 5000);
        server.command(`execute in minecraft:arenas_copy ${conditions} run say Copied chest ok`);
        server.command('say Copied chest bad');
        if (!/Copied chest ok/.test(await result)) throw new Error(`chest at ${at} lost its state or contents`);
        await sleep(500);
      }
    } finally {
      quitAll(bot);
    }
  },
};
