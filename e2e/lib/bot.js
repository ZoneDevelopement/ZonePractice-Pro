import mineflayer from 'mineflayer';
import { waitFor } from './util.js';

export async function joinBot(name) {
  const bot = mineflayer.createBot({ host: '127.0.0.1', port: 25599, username: name, version: '1.21.11', auth: 'offline' });
  bot.chatLog = [];
  bot.on('messagestr', (message) => bot.chatLog.push(message));
  await new Promise((resolve, reject) => {
    bot.once('spawn', resolve);
    bot.once('kicked', (reason) => reject(new Error(`${name} kicked: ${JSON.stringify(reason)}`)));
    bot.once('error', reject);
  });
  return bot;
}

export async function waitForChat(bot, regex, timeoutMs) {
  const start = bot.chatLog.length;
  let found;
  await waitFor(() => (found = bot.chatLog.slice(start).find((m) => regex.test(m))) !== undefined, timeoutMs, `${bot.username} chat ${regex}`);
  return found;
}

export async function clickItem(bot, itemName, timeoutMs = 10000) {
  let slot = -1;
  await waitFor(() => {
    const window = bot.currentWindow;
    if (!window) return false;
    slot = window.slots.findIndex((item, i) => i < window.inventoryStart && item && item.name === itemName);
    return slot >= 0;
  }, timeoutMs, `${bot.username} window with ${itemName}`);
  await bot.clickWindow(slot, 0, 0);
}

export const inArena = (bot) => bot.entity && bot.entity.position.y > 50;
export const inLobby = (bot) => bot.entity && bot.entity.position.y < 0;

export async function fightUntilDeath(attacker, victim, timeoutMs) {
  const chatStart = attacker.chatLog.length;
  const killed = () =>
    attacker.chatLog.slice(chatStart).some((m) => m.includes(`${victim.username} was killed by`)) || inLobby(victim);
  attacker.setQuickBarSlot(0);
  const deadline = Date.now() + timeoutMs;
  while (!killed() && Date.now() < deadline) {
    const target = attacker.players[victim.username]?.entity;
    if (target) {
      await attacker.lookAt(target.position.offset(0, target.height * 0.8, 0), true);
      if (attacker.entity.position.distanceTo(target.position) > 2.5) {
        attacker.setControlState('forward', true);
      } else {
        attacker.setControlState('forward', false);
        attacker.attack(target);
      }
    }
    // A sword recharges in 0.625 s; attacking sooner deals reduced damage.
    await new Promise((r) => setTimeout(r, 650));
  }
  attacker.clearControlStates();
  if (!killed()) throw new Error(`${victim.username} was not killed within ${timeoutMs} ms`);
}

export function quitAll(...bots) {
  for (const bot of bots) {
    try { bot.quit(); } catch {}
  }
}
