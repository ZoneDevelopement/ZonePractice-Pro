import { joinBot, waitForChat, clickItem, quitAll } from '../lib/bot.js';
import { sleep, waitFor } from '../lib/util.js';

// The first copy starts at -1000000 60 0; the source arena starts at 140 60 0.
const COPY_X = -1000000 - 140;
const blocks = [
  { x: 142, block: 'minecraft:chest[facing=south,type=right]', data: 'Items:[{Slot:0b,id:"minecraft:gold_ingot",count:3}]' },
  { x: 143, block: 'minecraft:chest[facing=south,type=left]', data: 'Items:[{Slot:0b,id:"minecraft:emerald",count:3}]' },
  { x: 145, block: 'minecraft:oak_sign', data: 'front_text:{messages:["hello","","",""]}' },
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
  name: 'arena copy: double chest contents and sign text are copied',
  async run({ server }) {
    const bot = await joinBot('E2EOp');
    try {
      await sleep(2000);
      for (const { x, block, data } of blocks)
        server.command(`execute in minecraft:arenas run setblock ${x} 61 2 ${block}{${data}}`);

      bot.chat('/setup');
      await clickItem(bot, 'nether_star');
      await clickSlot(bot, 10, 'Arena Manager'); // E2EBuild, after E2EArena
      await clickSlot(bot, 14, 'E2EBuild');
      const generated = waitForChat(bot, /has been successfully generated/, 60000);
      await clickSlot(bot, 23, 'Copies');
      await generated;

      server.command(`execute in minecraft:arenas_copy run forceload add ${COPY_X + 142} 2`);
      await sleep(2000);
      for (const { x, block, data } of blocks) {
        const at = `${x + COPY_X} 61 2`;
        const result = server.waitForOutput(/Copied block (ok|bad)/, 5000);
        server.command(`execute in minecraft:arenas_copy if block ${at} ${block}{${data}} run say Copied block ok`);
        server.command('say Copied block bad');
        if (!/Copied block ok/.test(await result)) throw new Error(`${block} at ${at} lost its state or data`);
        await sleep(500);
      }
    } finally {
      quitAll(bot);
    }
  },
};
