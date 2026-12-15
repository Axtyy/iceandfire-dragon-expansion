// Builds a hand-made dragon model: packs its UVs, paints its texture, writes the .bbmodel (texture embedded) and
// a standalone PNG, then reads the saved .bbmodel back and renders it from several angles.
// Usage: node tools/models/build.js twinfang [--no-render]
'use strict';
const fs = require('fs');
const path = require('path');
const bb = require('./bb');
const { paint } = require('./paint');

const name = process.argv[2] || 'twinfang';
const { root } = require('./' + name);
const OUT = path.join(__dirname, '..', '..', 'art', name);
fs.mkdirSync(path.join(OUT, 'renders'), { recursive: true });

const cubes = bb.allCubes(root);
const uvSize = bb.packUV(cubes);
const PX = 2; // texture pixels per model unit
const texture = bb.paintTexture(root, uvSize, PX, paint);
const file = path.join(OUT, name + '.bbmodel');
const png = bb.writeBBModel(file, name, root, uvSize, texture);
fs.writeFileSync(path.join(OUT, name + '.png'), png);
console.log(`${cubes.length} cubes, UV ${uvSize}x${uvSize}, texture ${texture.w}x${texture.h} -> ${path.relative(process.cwd(), file)}`);

if (process.argv.includes('--no-render')) process.exit(0);

// Render what was actually saved.
const saved = bb.readBBModel(file);
const b = bb.bounds(saved.root);
const c = b.lo.map((v, i) => (v + b.hi[i]) / 2), span = Math.max(...b.hi.map((v, i) => v - b.lo[i]));
const at = (dir, dist, lift = 0) => { const d = bb.norm(dir); return [c[0] + d[0] * dist, c[1] + d[1] * dist + lift, c[2] + d[2] * dist]; };
const head = [c[0], c[1] + span * 0.12, b.lo[2] + span * 0.16];
const views = {
  three_quarter: { eye: at([-1, 0.62, -0.85], span * 1.45), fov: 38 },
  three_quarter_frost: { eye: at([1, 0.55, -0.9], span * 1.45), fov: 38 },
  front: { eye: at([0, 0.22, -1], span * 1.45), fov: 38 },
  side_fire: { eye: at([-1, 0.12, 0], span * 1.6), fov: 38 },
  side_frost: { eye: at([1, 0.12, 0], span * 1.6), fov: 38 },
  top: { eye: at([0.0001, 1, 0.02], span * 1.55), fov: 40 },
  rear: { eye: at([0.8, 0.5, 1], span * 1.55), fov: 38 },
  heads: { eye: [head[0] - span * 0.08, head[1] + span * 0.1, head[2] - span * 0.62], target: head, fov: 40 },
};
const only = process.argv.find(a => a.startsWith('--view='));
for (const [vname, v] of Object.entries(views)) {
  if (only && only.slice(7) !== vname) continue;
  const img = bb.render(saved.root, saved.texture, saved.uvSize, Object.assign({ target: c, width: 1280, height: 800, ss: 2 }, v));
  fs.writeFileSync(path.join(OUT, 'renders', vname + '.png'), bb.encodePNG(img));
  console.log('rendered', vname);
}
