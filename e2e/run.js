import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { Server } from './lib/server.js';
import { sleep } from './lib/util.js';
import join from './scenarios/join.js';
import unranked from './scenarios/unranked.js';
import quitMidMatch from './scenarios/quit-mid-match.js';
import duel from './scenarios/duel.js';
import ranked from './scenarios/ranked.js';
import spectate from './scenarios/spectate.js';
import party from './scenarios/party.js';
import ffa from './scenarios/ffa.js';
import sumo from './scenarios/sumo.js';
import regen from './scenarios/regen.js';
import arenaCopy from './scenarios/arena-copy.js';

const scenarios = [join, unranked, quitMidMatch, duel, ranked, spectate, party, ffa, sumo, regen, arenaCopy];
const root = path.dirname(fileURLToPath(import.meta.url));
const pluginJar = process.env.ZPP_JAR;
const packetEventsVersion = process.env.ZPP_PACKETEVENTS;
if (!pluginJar || !packetEventsVersion) {
  console.error('Set ZPP_JAR and ZPP_PACKETEVENTS (use ./gradlew e2eTest).');
  process.exit(2);
}

const filter = process.argv[2];
const selected = filter ? scenarios.filter((s) => s.name.includes(filter)) : scenarios;
const server = new Server(root);
const results = [];

try {
  await server.prepare({ pluginJar, packetEventsVersion, ops: ['E2EOp', 'E2EDuA', 'E2EDuB', 'E2ERkA', 'E2ERkB', 'E2ESpA', 'E2ESpC', 'E2EPaA', 'E2EEvH', 'E2EEvB'] });
  console.log('Starting Paper 1.21.11...');
  await server.start();
  server.command('execute in minecraft:arenas run forceload add 0 0 30 30');
  server.command('execute in minecraft:arenas run fill 0 60 0 30 60 30 minecraft:smooth_stone');
  server.command('execute in minecraft:arenas run forceload add 40 0 70 30');
  server.command('execute in minecraft:arenas run fill 40 60 0 70 60 30 minecraft:smooth_stone');
  server.command('execute in minecraft:arenas run forceload add 100 0 120 20');
  server.command('execute in minecraft:arenas run fill 100 60 0 120 60 20 minecraft:water');
  server.command('execute in minecraft:arenas run fill 106 60 6 114 60 14 minecraft:smooth_stone');
  server.command('execute in minecraft:arenas run forceload add 140 0 170 30');
  server.command('execute in minecraft:arenas run fill 140 60 0 170 60 30 minecraft:smooth_stone');
  await sleep(2000);

  for (const scenario of selected) {
    const started = Date.now();
    try {
      await scenario.run({ server });
      results.push({ name: scenario.name, ok: true, ms: Date.now() - started });
      console.log(`PASS ${scenario.name}`);
    } catch (error) {
      results.push({ name: scenario.name, ok: false, ms: Date.now() - started, error });
      console.log(`FAIL ${scenario.name}\n  ${error.stack ?? error}`);
    }
    await sleep(3000);
  }
} finally {
  await server.stop();
}

const errors = server.pluginErrors();
console.log(`\n${results.filter((r) => r.ok).length}/${results.length} scenarios passed`);
if (errors.length) console.log(`Plugin errors in latest.log:\n${errors.join('\n')}`);
process.exit(results.every((r) => r.ok) && errors.length === 0 ? 0 : 1);
