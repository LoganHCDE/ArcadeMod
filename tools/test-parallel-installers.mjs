// On Windows, start two versions in one temporary folder. Neither needs a download or a game.
import assert from 'node:assert/strict';
import { execFile } from 'node:child_process';
import { mkdtempSync, readFileSync, readdirSync, rmSync, writeFileSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { join } from 'node:path';
import { promisify } from 'node:util';

const run = promisify(execFile);
const source = readFileSync('installer/arcade-mod-installer.cmd', 'utf8');
const folder = mkdtempSync(join(tmpdir(), 'arcade installer '));
try {
	for (const version of ['first', 'second']) {
		writeFileSync(join(folder, version + '.cmd'), source.replaceAll('@VERSION@', version));
	}
	// Two cmd processes can return the same first RANDOM value.
	const env = { ...process.env, TEMP: folder, TMP: folder, RANDOM: '1234' };
	async function help (version) {
		const { stdout } = await run('cmd.exe', ['/d', '/c', '.\\' + version + '.cmd', '-Help'],
				{ env, cwd: folder, windowsHide: true, timeout: 30000 });
		assert.ok(stdout.includes('Installs Arcade Mod ' + version + ' for Minecraft'), stdout);
	}
	const results = await Promise.allSettled([help('first'), help('second')]);
	for (const result of results) if (result.status === 'rejected') throw result.reason;
	assert.deepEqual(readdirSync(folder).sort(), ['first.cmd', 'second.cmd']);
} finally {
	rmSync(folder, { recursive: true, force: true });
}
