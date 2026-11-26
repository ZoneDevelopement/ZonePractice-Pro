import assert from 'node:assert/strict';
import Vec3 from 'vec3';
import { joinBot, inArena, inLobby, quitAll } from '../lib/bot.js';
import { sleep, waitFor } from '../lib/util.js';

export default {
  name: 'regen: block placed in a build match is removed after it',
  async run({ server }) {
    const a = await joinBot('E2EBdA');
    const b = await joinBot('E2EBdB');
    try {
      await sleep(2000);
      a.chat('/unranked BuildUHC');
      b.chat('/unranked BuildUHC');
      await waitFor(() => inArena(a) && inArena(b), 30000, 'both bots in the build arena');
      await sleep(6000);

      const items = a.inventory.items();
      const block = items.find((item) => /(_planks|cobblestone|_wool|_concrete)$/.test(item.name));
      if (!block) throw new Error(`no placeable block in inventory: ${items.map((item) => item.name).join(', ')}`);
      await a.equip(block, 'hand');
      const reference = a.blockAt(a.entity.position.floored().offset(1, -1, 0));
      await a.placeBlock(reference, new Vec3(0, 1, 0));
      const placed = reference.position.offset(0, 1, 0);
      const x = placed.x;
      const y = placed.y;
      const z = placed.z;

      // Each probe runs both checks; exactly one of them prints "Test passed" or "Test failed".
      const isRemoved = async () => {
        server.command(`execute in minecraft:arenas if block ${x} ${y} ${z} minecraft:air run say Test passed`);
        server.command(`execute in minecraft:arenas unless block ${x} ${y} ${z} minecraft:air run say Test failed`);
        const line = await server.waitForOutput(/Test (passed|failed)/, 5000);
        return /Test passed/.test(line);
      };

      assert.equal(await isRemoved(), false, 'placed block is present during the match');

      b.quit();
      await waitFor(() => inLobby(a), 30000, 'winner back in the lobby');

      const deadline = Date.now() + 30000;
      let removed = false;
      while (Date.now() < deadline) {
        if (await isRemoved()) {
          removed = true;
          break;
        }
        await sleep(2000);
      }
      if (!removed) throw new Error('placed block still present after rollback');
    } finally {
      quitAll(a, b);
    }
  },
};
