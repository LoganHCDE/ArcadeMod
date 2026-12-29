// Converts the OBJ files in tools/models to the mesh files the mod loads, and creates the textures of models that only
// have material colors. Run it after changing a model: node tools/convert-models.mjs
import {mkdirSync, readFileSync, writeFileSync} from 'node:fs';
import {dirname, join} from 'node:path';
import {fileURLToPath} from 'node:url';
import {crc32, deflateSync} from 'node:zlib';

const tools = dirname(fileURLToPath(import.meta.url));
const assets = join(tools, '../common/src/main/resources/assets/arcademod');

// Material colors become a texture of 4 by 4 cells with 4 by 4 pixels each. Block particles show one random cell.
const CELLS = 4;
const CELL_PIXELS = 4;

const read = file => readFileSync(join(tools, 'models', file), 'utf8').split(/\r?\n/).map(line => line.trim().split(/\s+/));

function readMaterials (name) {
	const materials = new Map();
	let current;
	for (const [key, ...values] of read(`${name}.mtl`)) {
		if (key === 'newmtl') materials.set(values[0], current = {color: [1, 1, 1], alpha: 1});
		if (key === 'Kd') current.color = values.map(Number);
		if (key === 'd') current.alpha = Number(values[0]);
	}
	return materials;
}

// Vertices are [x, y, z, u, v].
function readFaces (name) {
	const positions = [];
	const uvs = [];
	const faces = [];
	let material;
	for (const [key, ...values] of read(`${name}.obj`)) {
		if (key === 'v') positions.push(values.slice(0, 3).map(Number));
		if (key === 'vt') uvs.push([Number(values[0]), 1 - Number(values[1])]);
		if (key === 'usemtl') material = values[0];
		if (key === 'f') {
			const vertices = values.map(vertex => {
				const [position, uv] = vertex.split('/');
				return [...positions[position - 1], ...(uv ? uvs[uv - 1] : [0, 0])];
			});
			faces.push({material, vertices});
		}
	}
	return faces;
}

function area ({vertices}) {
	const sum = [0, 0, 0];
	for (let i = 1; i < vertices.length - 1; i++) {
		const a = [0, 1, 2].map(k => vertices[i][k] - vertices[0][k]);
		const b = [0, 1, 2].map(k => vertices[i + 1][k] - vertices[0][k]);
		for (let k = 0; k < 3; k++) sum[k] += a[(k + 1) % 3] * b[(k + 2) % 3] - a[(k + 2) % 3] * b[(k + 1) % 3];
	}
	return Math.hypot(...sum) / 2;
}

// Gives every material a cell, points the faces to it, and writes the texture. Free cells get the most common color.
function paint (name, faces, materials) {
	const areas = new Map([...materials.keys()].map(material => [material, 0]));
	for (const face of faces) areas.set(face.material, areas.get(face.material) + area(face));
	const main = [...areas].reduce((a, b) => b[1] > a[1] ? b : a)[0];
	const cells = [...materials.keys()];
	while (cells.length < CELLS * CELLS) cells.push(main);

	for (const face of faces) {
		const cell = cells.indexOf(face.material);
		const u = (cell % CELLS + 0.5) / CELLS;
		const v = (Math.floor(cell / CELLS) + 0.5) / CELLS;
		face.vertices = face.vertices.map(([x, y, z]) => [x, y, z, u, v]);
	}

	const size = CELLS * CELL_PIXELS;
	const pixels = Buffer.alloc(size * (size * 4 + 1));
	for (let y = 0; y < size; y++) {
		for (let x = 0; x < size; x++) {
			const {color, alpha} = materials.get(cells[Math.floor(y / CELL_PIXELS) * CELLS + Math.floor(x / CELL_PIXELS)]);
			pixels.set([...color, alpha].map(value => Math.round(value * 255)), y * (size * 4 + 1) + 1 + x * 4);
		}
	}
	writeFileSync(join(assets, `textures/block/${name}.png`), png(size, pixels));
}

function png (size, pixels) {
	const chunk = (type, data) => {
		const body = Buffer.concat([Buffer.from(type), data]);
		const length = Buffer.alloc(4);
		const checksum = Buffer.alloc(4);
		length.writeUInt32BE(data.length);
		checksum.writeUInt32BE(crc32(body));
		return Buffer.concat([length, body, checksum]);
	};
	const header = Buffer.alloc(13);
	header.writeUInt32BE(size, 0);
	header.writeUInt32BE(size, 4);
	header.set([8, 6, 0, 0, 0], 8); // 8 bits per channel, RGBA
	return Buffer.concat([
		Buffer.from([0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A]),
		chunk('IHDR', header), chunk('IDAT', deflateSync(pixels, {level: 9})), chunk('IEND', Buffer.alloc(0)),
	]);
}

// Moves the edges of a rectangular texture area inwards to whole pixels. An edge inside a pixel shows a part of that pixel,
// which is a thin line if the pixel belongs to the next area.
function snapToPixels (face, textureSize) {
	const tolerance = 0.06;
	const inset = 0.02;
	for (const k of [3, 4]) {
		const pixels = face.vertices.map(vertex => vertex[k] * textureSize);
		const start = Math.min(...pixels);
		const end = Math.max(...pixels);
		const isStart = pixels.map(pixel => pixel - start < tolerance);
		// Only straight edges can be moved, and an area needs at least one whole pixel.
		if (pixels.some((pixel, i) => !isStart[i] && end - pixel > tolerance)) continue;
		const first = Math.ceil(start - tolerance);
		const last = Math.floor(end + tolerance);
		if (last <= first) continue;
		face.vertices.forEach((vertex, i) => vertex[k] = (isStart[i] ? first + inset : last - inset) / textureSize);
	}
}

// Keeps the part of a polygon above (side 1) or below (side -1) a height.
function clip (vertices, height, side) {
	const result = [];
	vertices.forEach((vertex, i) => {
		const next = vertices[(i + 1) % vertices.length];
		const distance = (vertex[1] - height) * side;
		const nextDistance = (next[1] - height) * side;
		if (distance >= 0) result.push(vertex);
		if (distance * nextDistance < 0) {
			const t = distance / (distance - nextDistance);
			result.push(vertex.map((value, k) => value + (next[k] - value) * t));
		}
	});
	return result;
}

// Splits a convex polygon into quads. A quad with two equal vertices at the end is a triangle.
function toQuads (vertices) {
	const quads = [];
	for (let i = 1; i < vertices.length - 1; i += 2) {
		quads.push([vertices[0], vertices[i], vertices[i + 1], vertices[i + 2] ?? vertices[i + 1]]);
	}
	return quads;
}

function writeMesh (name, faces) {
	const quads = faces
		.filter(face => face.vertices.length > 2 && area(face) > 1e-7)
		.flatMap(face => toQuads(face.vertices))
		.map(quad => JSON.stringify(quad.flat().map(value => Number(value.toFixed(5)) + 0)));
	writeFileSync(join(assets, `meshes/${name}.json`), `{"quads": [\n${quads.join(',\n')}\n]}\n`);
	console.log(`${name}: ${quads.length} quads`);
}

function half (faces, side) {
	return faces.map(face => ({
		...face,
		vertices: clip(face.vertices, 1, side).map(([x, y, z, u, v]) => [x, side > 0 ? y - 1 : y, z, u, v]),
	}));
}

mkdirSync(join(assets, 'meshes'), {recursive: true});

for (const name of ['snake_machine', 'tetris_machine', 'pacman_machine', 'pong_machine', 'space_invaders_machine']) {
	const faces = readFaces(name);
	// The snake machine has a real texture. Its width is in the header of the file.
	if (name === 'snake_machine') {
		const textureSize = readFileSync(join(assets, `textures/block/${name}.png`)).readUInt32BE(16);
		faces.forEach(face => snapToPixels(face, textureSize));
	} else paint(name, faces, readMaterials(name));
	writeMesh(name, faces);
	writeMesh(`${name}_lower`, half(faces, -1));
	writeMesh(`${name}_upper`, half(faces, 1));
}

// The glass comes last, so it is drawn over the cabinet when nothing sorts the quads.
const counter = [...readFaces('prize_counter'), ...readFaces('prize_counter_glass')];
paint('prize_counter', counter, new Map([...readMaterials('prize_counter'), ...readMaterials('prize_counter_glass')]));
writeMesh('prize_counter', counter);
