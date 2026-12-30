// Run from the repository root with Node, sh and curl. All downloads use local files.
import assert from 'node:assert/strict';
import { spawnSync } from 'node:child_process';
import { createHash } from 'node:crypto';
import { existsSync, mkdirSync, mkdtempSync, readFileSync, readdirSync, rmSync, writeFileSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { join } from 'node:path';
import { pathToFileURL } from 'node:url';

const root = mkdtempSync(join(tmpdir(), 'arcade-api-folder-'));
const api = 'fabric-api-0.119.4+1.21.4.jar';
const older = 'fabric-api-0.110.0+1.21.4.jar';
const newer = 'fabric-api-0.120.1+1.21.4.jar';
const hash = text => createHash('sha256').update(text).digest('hex');
const script = join(root, 'install.sh');
const failures = [];
try {
	writeFileSync(join(root, api), 'api');
	const url = pathToFileURL(root).href;
	const tokens = {
		MINECRAFT_VERSION: '1.21.4', VERSION: '3.0.0', DOWNLOAD_URL: url,
		SHA256_FABRIC: hash('mod'), SHA256_QUILT: hash('mod'),
		FABRIC_API_VERSION: '0.119.4+1.21.4', FABRIC_API_SHA256: hash('api'), FABRIC_API_URL: url + '/' + api
	};
	writeFileSync(script, readFileSync('installer/arcade-mod-installer.sh', 'utf8')
		.replace(/@(\w+)@/g, (key, name) => tokens[name] ?? key));

	for (const loader of ['fabric', 'quilt']) {
		const mod = `arcademod-${loader}-1.21.4-3.0.0.jar`;
		writeFileSync(join(root, mod), 'mod');
		for (const name of [older, api, newer, mod]) {
			const game = mkdtempSync(join(root, loader + '-'));
			const mods = join(game, 'mods');
			const folder = join(mods, name);
			mkdirSync(folder, { recursive: true });
			writeFileSync(join(folder, 'keep.txt'), 'keep');
			const previous = join(mods, `arcademod-${loader}-1.21.4-2.0.0.jar`);
			writeFileSync(previous, 'previous');
			const result = spawnSync('sh', [script, '--loader', loader, '--directory', game.replaceAll('\\', '/'), '--yes'],
				{ encoding: 'utf8', timeout: 30000, windowsHide: true });
			if (result.error) throw result.error;
			try {
				assert.ok(existsSync(join(folder, 'keep.txt')), 'folder lost');
				assert.equal(readFileSync(join(folder, 'keep.txt'), 'utf8'), 'keep');
				if (name === api || name === mod) {
					assert.equal(result.status, 1);
					assert.match(result.stderr, /A folder already exists/);
					assert.equal(readFileSync(previous, 'utf8'), 'previous');
					assert.ok(!existsSync(join(mods, name === api ? mod : api)));
				} else {
					assert.equal(result.status, 0, result.stderr);
					assert.equal(readFileSync(join(mods, api), 'utf8'), 'api');
					assert.equal(readFileSync(join(mods, mod), 'utf8'), 'mod');
					assert.ok(!existsSync(previous));
				}
				assert.ok(!readdirSync(mods).some(file => file.startsWith('.arcademod-')));
			} catch (error) {
				failures.push(`${loader} ${name}: ${error.message}`);
			}
		}
	}
	assert.deepEqual(failures, []);
} finally {
	rmSync(root, { recursive: true, force: true });
}
