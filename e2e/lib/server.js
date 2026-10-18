import { spawn } from 'node:child_process';
import { existsSync, readFileSync } from 'node:fs';
import fs from 'node:fs/promises';
import path from 'node:path';
import readline from 'node:readline';
import { offlineUuid, sleep, waitFor } from './util.js';

const headers = { 'User-Agent': 'ZonePracticePro-E2E' };

async function fetchJson(url) {
  const response = await fetch(url, { headers });
  if (!response.ok) throw new Error(`GET ${url} failed: ${response.status} ${response.statusText}`);
  return response.json();
}

async function downloadTo(url, target) {
  const response = await fetch(url, { headers });
  if (!response.ok) throw new Error(`Download ${url} failed: ${response.status} ${response.statusText}`);
  const partial = `${target}.part`;
  await fs.writeFile(partial, Buffer.from(await response.arrayBuffer()));
  await fs.rename(partial, target);
}

async function ensureCached(url, target) {
  if (!existsSync(target)) await downloadTo(url, target);
  return target;
}

export class Server {
  constructor(root) {
    this.root = root;
    this.dir = path.join(root, 'server');
    this.cache = path.join(root, '.cache');
    this.output = [];
    this.process = null;
  }

  async prepare({ pluginJar, packetEventsVersion, ops }) {
    await fs.rm(this.dir, { recursive: true, force: true });
    await fs.cp(path.join(this.root, 'template'), this.dir, { recursive: true });
    await fs.mkdir(this.cache, { recursive: true });

    const builds = await fetchJson('https://fill.papermc.io/v3/projects/paper/versions/1.21.11/builds');
    const build = builds.find((b) => b.channel === 'STABLE');
    if (!build) throw new Error('No STABLE Paper 1.21.11 build found');
    const paper = build.downloads['server:default'];
    const paperJar = await ensureCached(paper.url, path.join(this.cache, paper.name));
    await fs.copyFile(paperJar, path.join(this.dir, 'paper.jar'));

    const query = new URLSearchParams({ loaders: '["paper"]', game_versions: '["1.21.11"]' });
    const versions = await fetchJson(`https://api.modrinth.com/v2/project/packetevents/version?${query}`);
    const version = versions.find((v) => v.version_number === `${packetEventsVersion}+spigot`);
    if (!version) throw new Error(`PacketEvents ${packetEventsVersion}+spigot not found on Modrinth`);
    const file = version.files.find((f) => f.primary);
    if (!file) throw new Error(`PacketEvents ${packetEventsVersion}+spigot has no primary file`);
    const packetEventsJar = await ensureCached(file.url, path.join(this.cache, file.filename));
    await fs.copyFile(packetEventsJar, path.join(this.dir, 'plugins', file.filename));

    await fs.copyFile(pluginJar, path.join(this.dir, 'plugins', 'ZonePracticePro.jar'));
    await fs.writeFile(
      path.join(this.dir, 'ops.json'),
      JSON.stringify(ops.map((name) => ({ uuid: offlineUuid(name), name, level: 4, bypassesPlayerLimit: false })), null, 2),
    );
  }

  start(timeoutMs = 240000) {
    return new Promise((resolve, reject) => {
      let timer;
      let settled = false;
      const finish = (error) => {
        if (settled) return;
        settled = true;
        clearTimeout(timer);
        if (error) reject(error);
        else resolve();
      };
      const fail = (error) => {
        if (!settled && this.process.exitCode === null && this.process.signalCode === null) this.process.kill('SIGKILL');
        finish(error);
      };

      this.process = spawn('java', ['-Xms1G', '-Xmx2G', '-jar', 'paper.jar', '--nogui'], { cwd: this.dir, stdio: 'pipe' });
      timer = setTimeout(() => fail(new Error(`Server not ready after ${timeoutMs} ms`)), timeoutMs);

      const onLine = (line) => {
        this.output.push(line);
        if (process.env.E2E_VERBOSE) console.log(`[server] ${line}`);
        if (line.includes('ZonePractice Pro is ready.')) finish();
      };
      for (const stream of [this.process.stdout, this.process.stderr]) {
        readline.createInterface({ input: stream }).on('line', onLine);
      }
      this.process.on('error', fail);
      this.process.on('exit', (code) => finish(new Error(`Server exited with code ${code} before it was ready`)));
    });
  }

  command(cmd) {
    this.process.stdin.write(cmd + '\n');
  }

  async waitForOutput(regex, timeoutMs) {
    const start = this.output.length;
    let found;
    await waitFor(() => (found = this.output.slice(start).find((line) => regex.test(line))) !== undefined, timeoutMs, `server output ${regex}`);
    return found;
  }

  async stop() {
    const child = this.process;
    if (!child || child.exitCode !== null || child.signalCode !== null) return;
    this.command('stop');
    const exited = new Promise((resolve) => child.once('exit', resolve));
    let timer;
    const timedOut = await Promise.race([
      exited.then(() => false),
      new Promise((resolve) => { timer = setTimeout(() => resolve(true), 60000); }),
    ]);
    clearTimeout(timer);
    if (timedOut) child.kill('SIGKILL');
  }

  pluginErrors() {
    const log = path.join(this.dir, 'logs', 'latest.log');
    if (!existsSync(log)) return [];
    const matches = readFileSync(log, 'utf8').split('\n').filter((line) =>
      line.includes('dev.nandi0813') || (line.includes('ERROR') && line.includes('ZonePractice')));
    return [...new Set(matches)].slice(0, 50);
  }
}
