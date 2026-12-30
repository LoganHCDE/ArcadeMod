// Runs the installers against throwaway launcher instances. Usage: node tools/test-installers.mjs
// Needs "sh" on the PATH, and on Windows also tests the .cmd installer.
import { execFile } from 'node:child_process';
import { createHash } from 'node:crypto';
import { existsSync, mkdirSync, mkdtempSync, readFileSync, rmSync, writeFileSync } from 'node:fs';
import { createServer } from 'node:http';
import { tmpdir } from 'node:os';
import { join, resolve } from 'node:path';
import { promisify } from 'node:util';

const run = promisify(execFile);
const temporary = mkdtempSync(join(tmpdir(), 'arcademod-installer-test-'));
const jar = 'not really a jar';
const file = 'arcademod-forge-1.21.4-0.0.0.jar';
let downloads = 0;
const server = createServer((request, response) => {
	downloads++;
	response.end(jar);
});
await new Promise(done => server.listen(0, '127.0.0.1', done));
const source = `http://127.0.0.1:${server.address().port}`;

// Fills in an installer the way the release task does.
function prepare (name, newline) {
	const tokens = { VERSION: '0.0.0', MINECRAFT_VERSION: '1.21.4', SHA256_FORGE: createHash('sha256').update(jar).digest('hex') };
	const text = readFileSync(resolve(import.meta.dirname, '../installer', name), 'utf8')
		.replace(/@(\w+)@/g, (token, key) => tokens[key] ?? token)
		.replace(/\r?\n/g, newline);
	writeFileSync(join(temporary, name), text);
	return join(temporary, name);
}

const installers = {
	sh: directory => run('sh', [prepare('arcade-mod-installer.sh', '\n'), '--loader', 'forge', '--yes',
		'--directory', directory.replaceAll('\\', '/'), '--source', source]),
};
if (process.platform === 'win32') {
	// The .cmd file copies itself to %TEMP% under a random name, so keep it apart from other installers that run.
	const env = { ...process.env, TEMP: temporary, TMP: temporary };
	installers.cmd = directory => run('cmd', ['/c', prepare('arcade-mod-installer.cmd', '\r\n'), '-Loader', 'forge', '-Yes',
		'-Directory', directory, '-Source', source], { env });
}

let failures = 0;
try {
	for (const [installer, install] of Object.entries(installers)) {
		// The launcher chooses the game folder on first start. Do not guess its name.
		const fresh = join(temporary, `${installer}-new`);
		mkdirSync(fresh);
		writeFileSync(join(fresh, 'instance.cfg'), 'InstanceType=OneSix\n');
		const before = downloads;
		let refused = false;
		try {
			await install(fresh);
		} catch (error) {
			refused = error.code === 1 && (error.stdout + error.stderr).includes('has no game folder yet');
		}
		const untouched = downloads === before && !existsSync(join(fresh, 'mods'));
		if (!refused || !untouched) failures++;
		console.log(`${refused && untouched ? 'ok  ' : 'FAIL'} ${installer}: instance before first launch`);

		// Prism Launcher and MultiMC keep the game folder inside the instance folder, under one of two names.
		for (const game of ['minecraft', '.minecraft']) {
			const instance = join(temporary, `${installer}-${game}`);
			mkdirSync(join(instance, game), { recursive: true });
			writeFileSync(join(instance, 'instance.cfg'), 'InstanceType=OneSix\n');
			await install(instance);
			const passed = existsSync(join(instance, game, 'mods', file)) && !existsSync(join(instance, 'mods'));
			if (!passed) failures++;
			console.log(`${passed ? 'ok  ' : 'FAIL'} ${installer}: instance with a ${game} folder`);
		}
		// Any other folder is used as it is, also if it has a folder with that name.
		const plain = join(temporary, `${installer}-plain`);
		mkdirSync(join(plain, 'minecraft'), { recursive: true });
		await install(plain);
		const passed = existsSync(join(plain, 'mods', file));
		if (!passed) failures++;
		console.log(`${passed ? 'ok  ' : 'FAIL'} ${installer}: plain folder`);
	}
} finally {
	server.close();
	rmSync(temporary, { recursive: true, force: true });
}
process.exitCode = failures ? 1 : 0;
