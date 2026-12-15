// Twinfang, built from scratch as a Blockbench model: a four-legged winged dragon with two necks, a fire head
// (swept horns) and a frost head (ice-crystal crown), a body split fire/frost down the spine, membrane wings and
// a forked tail ending in a fire blade and an ice blade.
// Usage: node tools/models/twinfang.js   ->  art/twinfang/twinfang.bbmodel (+ texture png)
'use strict';
const path = require('path');
const fs = require('fs');
const bb = require('./bb');
const { Group, Cube } = bb;

const OUT = path.join(__dirname, '..', '..', 'art', 'twinfang');
fs.mkdirSync(OUT, { recursive: true });

// ------------------------------------------------------------------------------------------------ building helpers
const bone = (name, pivot, rot = [0, 0, 0]) => new Group(name, pivot.slice(), rot.slice());
/** A box starting at pivot and running `len` along an axis; w = width across, h = the other cross size. */
function seg(name, p, axis, len, w, h, tags, opts = {}) {
  const [x, y, z] = p;
  let a, b;
  switch (axis) {
    case '-z': a = [x - w / 2, y - h / 2, z - len]; b = [x + w / 2, y + h / 2, z]; break;
    case '+z': a = [x - w / 2, y - h / 2, z]; b = [x + w / 2, y + h / 2, z + len]; break;
    case '-y': a = [x - w / 2, y - len, z - h / 2]; b = [x + w / 2, y, z + h / 2]; break;
    case '+y': a = [x - w / 2, y, z - h / 2]; b = [x + w / 2, y + len, z + h / 2]; break;
    case '+x': a = [x, y - h / 2, z - w / 2]; b = [x + len, y + h / 2, z + w / 2]; break;
    case '-x': a = [x - len, y - h / 2, z - w / 2]; b = [x, y + h / 2, z + w / 2]; break;
  }
  return new Cube(name, a, b, Object.assign({ tags, origin: p.slice() }, opts));
}
const end = (p, axis, len) => {
  const q = p.slice(), i = { x: 0, y: 1, z: 2 }[axis[1]];
  q[i] += axis[0] === '+' ? len : -len;
  return q;
};
const SIDES = [{ s: -1, side: 'fire' }, { s: 1, side: 'frost' }];

const root = bone('twinfang', [0, 0, 0]);
const body = bone('body', [0, 23, 2], [3, 0, 0]);
root.add(body);

// ------------------------------------------------------------------------------------------------ torso
const T = { kind: 'body', side: 'split' };
body.add(
  new Cube('chest', [-8, 16, -16], [8, 30, 0], { tags: T }),
  new Cube('belly', [-7.5, 16.5, 0], [7.5, 29, 13], { tags: T }),
  new Cube('hips', [-6.5, 18, 13], [6.5, 28, 23], { tags: T }),
  new Cube('keel', [-5, 14.6, -14], [5, 16.2, -3], { tags: T }),
  new Cube('shoulder_l', [-8.6, 26, -15], [-3.5, 31.5, -5], { tags: T }),
  new Cube('shoulder_r', [3.5, 26, -15], [8.6, 31.5, -5], { tags: T }),
  new Cube('haunch_l', [-7.8, 18.5, 13.5], [-3.5, 27.5, 22], { tags: T }),
  new Cube('haunch_r', [3.5, 18.5, 13.5], [7.8, 27.5, 22], { tags: T }),
);
// Dorsal spines, alternating fire and frost.
[[-13, 31.5, 4.5], [-8, 31.5, 5.5], [-3, 30, 6], [2, 29, 5.5], [7, 29, 5], [12, 29, 4.5], [16, 28, 4], [20, 28, 3.5]].forEach(([z, y, len], i) => {
  const sp = bone('spine' + i, [0, y, z], [38, 0, 0]);
  sp.add(seg('spine' + i, [0, y, z], '+y', len, 1.2, 2.6, { kind: 'spike', side: i % 2 ? 'frost' : 'fire' }));
  body.add(sp);
});

// ------------------------------------------------------------------------------------------------ two necks and heads
for (const { s, side } of SIDES) {
  const x = s * 4.6;
  let p = [x, 27.5, -15];
  const rots = [[38, -s * 26, 0], [-10, -s * 4, 0], [-12, s * 2, 0], [-12, 0, 0]];
  const lens = [9, 8, 7, 6], widths = [7.6, 6.9, 6.2, 5.6];
  let parent = body;
  for (let i = 0; i < 4; i++) {
    const g = bone(`neck${i + 1}_${side}`, p, rots[i]);
    g.add(seg(`neck${i + 1}_${side}`, p, '-z', lens[i] + 0.6, widths[i], widths[i], { kind: 'neck', side }));
    // A spine on each neck segment: horn on the fire neck, crystal on the frost neck.
    const sp = bone(`neck_spine${i}_${side}`, [x, p[1] + widths[i] / 2, p[2] - lens[i] / 2], [40, 0, 0]);
    sp.add(seg(`neck_spine${i}_${side}`, sp.origin, '+y', 3.4 - i * 0.4, 1, 2, { kind: side === 'fire' ? 'spike' : 'crystal', side }));
    g.add(sp);
    parent.add(g);
    parent = g;
    p = end(p, '-z', lens[i]);
  }
  const head = bone(`head_${side}`, p, [-26, -s * 4, 0]);
  parent.add(head);
  const [hx, hy, hz] = p;
  const H = { kind: 'head', side };
  if (side === 'fire') {
    head.add(
      new Cube('skull_fire', [hx - 3.6, hy - 3.5, hz - 8], [hx + 3.6, hy + 3.5, hz + 0.5], { tags: H }),
      new Cube('snout_fire', [hx - 2.6, hy - 3, hz - 17], [hx + 2.6, hy + 1.3, hz - 7.5], { tags: H }),
      new Cube('nose_fire', [hx - 1.8, hy + 1.3, hz - 16.5], [hx + 1.8, hy + 2.1, hz - 12], { tags: H }),
      new Cube('brow_l_fire', [hx - 3.9, hy + 2.6, hz - 8.6], [hx - 1.2, hy + 3.9, hz - 3.6], { tags: { kind: 'horn', side } }),
      new Cube('brow_r_fire', [hx + 1.2, hy + 2.6, hz - 8.6], [hx + 3.9, hy + 3.9, hz - 3.6], { tags: { kind: 'horn', side } }),
      new Cube('eye_l_fire', [hx - 3.8, hy + 0.7, hz - 7.3], [hx - 3.5, hy + 2.1, hz - 4.8], { tags: { kind: 'eye', side } }),
      new Cube('eye_r_fire', [hx + 3.5, hy + 0.7, hz - 7.3], [hx + 3.8, hy + 2.1, hz - 4.8], { tags: { kind: 'eye', side } }),
      new Cube('teeth_l_fire', [hx - 2.4, hy - 3.8, hz - 16.6], [hx - 1.9, hy - 3, hz - 9], { tags: { kind: 'tooth', side } }),
      new Cube('teeth_r_fire', [hx + 1.9, hy - 3.8, hz - 16.6], [hx + 2.4, hy - 3, hz - 9], { tags: { kind: 'tooth', side } }),
    );
    // Two pairs of horns swept back, the upper ones curling up at the tips.
    for (const t of [-1, 1]) {
      const h1 = bone(`horn_${t < 0 ? 'l' : 'r'}_fire`, [hx + t * 2.3, hy + 3.2, hz - 1.5], [-26, t * 16, 0]);
      h1.add(seg(h1.name, h1.origin, '+z', 8, 1.9, 1.9, { kind: 'horn', side, len: 8, root: h1.origin[2] }));
      const tip = bone(h1.name + '_tip', end(h1.origin, '+z', 8), [-34, t * 6, 0]);
      tip.add(seg(tip.name, tip.origin, '+z', 6.5, 1.3, 1.3, { kind: 'horn', side, tip: true }));
      h1.add(tip);
      const h2 = bone(`horn2_${t < 0 ? 'l' : 'r'}_fire`, [hx + t * 3.5, hy + 0.8, hz - 1.5], [-6, t * 38, 0]);
      h2.add(seg(h2.name, h2.origin, '+z', 6, 1.4, 1.4, { kind: 'horn', side }));
      const tip2 = bone(h2.name + '_tip', end(h2.origin, '+z', 6), [-20, t * 10, 0]);
      tip2.add(seg(tip2.name, tip2.origin, '+z', 3.5, 1, 1, { kind: 'horn', side, tip: true }));
      h2.add(tip2);
      head.add(h1, h2);
    }
    const jaw = bone('jaw_fire', [hx, hy - 2.5, hz - 2], [-16, 0, 0]);
    jaw.add(new Cube('jaw_fire', [hx - 2.4, hy - 4.8, hz - 16], [hx + 2.4, hy - 2.5, hz - 2], { tags: H }),
      new Cube('lower_teeth_l_fire', [hx - 2.1, hy - 2.5, hz - 15], [hx - 1.6, hy - 1.7, hz - 8], { tags: { kind: 'tooth', side } }),
      new Cube('lower_teeth_r_fire', [hx + 1.6, hy - 2.5, hz - 15], [hx + 2.1, hy - 1.7, hz - 8], { tags: { kind: 'tooth', side } }));
    head.add(jaw);
  } else {
    head.add(
      new Cube('skull_frost', [hx - 3.4, hy - 3.5, hz - 7], [hx + 3.4, hy + 3.1, hz + 0.5], { tags: H }),
      new Cube('snout_frost', [hx - 2.5, hy - 3, hz - 14.5], [hx + 2.5, hy + 0.8, hz - 6.5], { tags: H }),
      new Cube('eye_l_frost', [hx - 3.6, hy + 0.4, hz - 6.3], [hx - 3.3, hy + 1.8, hz - 4]),
      new Cube('eye_r_frost', [hx + 3.3, hy + 0.4, hz - 6.3], [hx + 3.6, hy + 1.8, hz - 4]),
      new Cube('teeth_l_frost', [hx - 2.3, hy - 3.8, hz - 14.2], [hx - 1.8, hy - 3, hz - 8]),
      new Cube('teeth_r_frost', [hx + 1.8, hy - 3.8, hz - 14.2], [hx + 2.3, hy - 3, hz - 8]),
    );
    head.children.filter(c => c.name.startsWith('eye')).forEach(c => { c.tags = { kind: 'eye', side }; });
    head.children.filter(c => c.name.startsWith('teeth')).forEach(c => { c.tags = { kind: 'tooth', side }; });
    // A crown of ice crystals fanning out behind the skull, tallest in the middle.
    [-56, -28, 0, 28, 56].forEach((a, i) => {
      const len = 9.5 - Math.abs(a) / 10;
      const cr = bone(`crown${i}_frost`, [hx + Math.sin(a * Math.PI / 180) * 2.4, hy + 2.6, hz - 2], [42, 0, -a * 0.85]);
      cr.add(seg(cr.name, cr.origin, '+y', len, 1.5, 1.5, { kind: 'crystal', side }));
      cr.add(seg(cr.name + '_shard', [cr.origin[0], cr.origin[1] + len * 0.35, cr.origin[2]], '+y', len * 0.35, 2.3, 2.3, { kind: 'crystal', side }));
      head.add(cr);
    });
    for (const t of [-1, 1]) {
      const ch = bone(`cheek_${t < 0 ? 'l' : 'r'}_frost`, [hx + t * 3.3, hy - 1.2, hz - 3], [-12, t * 42, 0]);
      ch.add(seg(ch.name, ch.origin, '+z', 4.5, 1.1, 1.1, { kind: 'crystal', side }));
      head.add(ch);
    }
    const jaw = bone('jaw_frost', [hx, hy - 2.5, hz - 2], [-12, 0, 0]);
    jaw.add(new Cube('jaw_frost', [hx - 2.3, hy - 4.6, hz - 14], [hx + 2.3, hy - 2.5, hz - 2], { tags: H }),
      new Cube('lower_teeth_l_frost', [hx - 2, hy - 2.5, hz - 13], [hx - 1.5, hy - 1.7, hz - 7.5], { tags: { kind: 'tooth', side } }),
      new Cube('lower_teeth_r_frost', [hx + 1.5, hy - 2.5, hz - 13], [hx + 2, hy - 1.7, hz - 7.5], { tags: { kind: 'tooth', side } }));
    head.add(jaw);
  }
}

// ------------------------------------------------------------------------------------------------ legs
function toes(parent, p, side, netPitch, count = 3) {
  const spread = count === 3 ? [-20, 0, 20] : [-14, 14];
  spread.forEach((yaw, i) => {
    const tp = [p[0] + Math.sin(yaw * Math.PI / 180) * 1.3, p[1], p[2]];
    const toe = bone(`toe${i}_${parent.name}`, tp, [90 - netPitch, yaw, 0]);
    toe.add(seg(toe.name, tp, '-y', 3.6, 1.6, 1.8, { kind: 'limb', side }));
    const claw = bone(toe.name + '_claw', end(tp, '-y', 3.4), [34, 0, 0]);
    claw.add(seg(claw.name, claw.origin, '-y', 2.2, 1.1, 1.3, { kind: 'claw', side }));
    toe.add(claw);
    parent.add(toe);
  });
}
const feet = { front: [], hind: [] };
for (const { s, side } of SIDES) {
  // Front legs.
  const sh = bone(`arm_${side}`, [s * 6.6, 21, -9], [-18, 0, -s * 4]);
  sh.add(seg(sh.name, sh.origin, '-y', 10, 5.4, 6, { kind: 'limb', side }));
  const fa = bone(`forearm_${side}`, end(sh.origin, '-y', 10), [34, 0, 0]);
  fa.add(seg(fa.name, fa.origin, '-y', 9, 4.2, 4.4, { kind: 'limb', side }));
  const paw = bone(`paw_${side}`, end(fa.origin, '-y', 9), [-16, 0, 0]);
  paw.add(seg(paw.name, paw.origin, '-y', 3, 4, 3.2, { kind: 'limb', side }));
  toes(paw, end(paw.origin, '-y', 3), side, 3 - 18 + 34 - 16);
  fa.add(paw); sh.add(fa); body.add(sh);
  feet.front.push(sh);
  // Hind legs.
  const th = bone(`thigh_${side}`, [s * 6.9, 23.5, 18], [32, 0, -s * 3]);
  th.add(seg(th.name, th.origin, '-y', 12, 7, 8.4, { kind: 'limb', side }));
  const shin = bone(`shin_${side}`, end(th.origin, '-y', 12), [-72, 0, 0]);
  shin.add(seg(shin.name, shin.origin, '-y', 10, 5, 5.2, { kind: 'limb', side }));
  const foot = bone(`foot_${side}`, end(shin.origin, '-y', 10), [52, 0, 0]);
  foot.add(seg(foot.name, foot.origin, '-y', 7, 4, 3.8, { kind: 'limb', side }));
  toes(foot, end(foot.origin, '-y', 7), side, 3 + 32 - 72 + 52);
  shin.add(foot); th.add(shin); body.add(th);
  feet.hind.push(th);
}

// ------------------------------------------------------------------------------------------------ wings
// Built in a rest plane (arm along X, membranes hanging along -Y), then the wing root folds that plane back
// (rx -90: -Y becomes +Z) and raises and sweeps the whole wing.
for (const { s, side } of SIDES) {
  const ax = s > 0 ? '+x' : '-x';
  const rootP = [s * 7.2, 30, -9];
  const wing = bone(`wing_${side}`, rootP, [-90, -s * 14, s * 34]);
  wing.add(seg('humerus_' + side, rootP, ax, 15, 3, 3, { kind: 'wingbone', side }));
  // Inner membrane from the arm back to the flank, tapering toward the wrist.
  const membrane = (name, top, x0, len, depth, shape, zoff) => new Cube(name,
    [x0, top - depth, rootP[2] + zoff], [x0 + s * len, top, rootP[2] + zoff],
    { tags: { kind: 'membrane', side, x0, len, depth, top, shape, s } });
  wing.add(membrane('membrane_arm_' + side, rootP[1], rootP[0], 34, 19, 'taper', 0.12));
  const elbowP = end(rootP, ax, 15);
  const fore = bone('forearm_wing_' + side, elbowP, [0, 0, s * 8]);
  fore.add(seg('forearm_wing_' + side, elbowP, ax, 19, 2.4, 2.4, { kind: 'wingbone', side }));
  wing.add(fore);
  const wrist = end(elbowP, ax, 19);
  const thumb = bone('thumb_' + side, wrist, [0, 0, s * 60]);
  thumb.add(seg('thumb_' + side, wrist, ax, 3, 1.2, 1.2, { kind: 'claw', side }));
  fore.add(thumb);
  const fans = [4, 28, 52, 78], lens = [35, 39, 33, 26];
  fans.forEach((fan, i) => {
    const f = bone(`finger${i}_${side}`, wrist, [0, 0, -s * fan]);
    f.add(seg(f.name, wrist, ax, lens[i], 1.5, 1.5, { kind: 'wingbone', side }));
    const gap = (i < 3 ? fans[i + 1] - fan : 30) * Math.PI / 180;
    const depth = Math.min(lens[i] * Math.sin(gap) * 1.05, 21);
    f.add(membrane(`membrane${i}_${side}`, wrist[1], wrist[0], lens[i], depth, i < 3 ? 'tri' : 'scallop', 0.04 * (i + 1)));
    const claw = bone(f.name + '_tip', end(wrist, ax, lens[i]), [0, 0, -s * 12]);
    claw.add(seg(claw.name, claw.origin, ax, 1.6, 0.9, 0.9, { kind: 'claw', side }));
    f.add(claw);
    fore.add(f);
  });
  body.add(wing);
}

// ------------------------------------------------------------------------------------------------ tail with twin blades
{
  let p = [0, 24, 22.5], parent = body;
  const lens = [9, 9, 9, 8, 8, 7, 7], ws = [9, 8, 7, 6, 5, 4, 3.2];
  const rx = [16, 6, -4, -6, -4, 2, 4], ry = [-6, 12, 14, -10, -16, 8, 12];
  for (let i = 0; i < lens.length; i++) {
    const g = bone('tail' + i, p, [rx[i], ry[i], 0]);
    g.add(seg('tail' + i, p, '+z', lens[i] + 0.5, ws[i], ws[i] * 0.92, { kind: 'tail', side: 'split' }));
    if (i < 6) {
      const sp = bone('tail_spine' + i, [0, p[1] + ws[i] * 0.46, p[2] + lens[i] / 2], [40, 0, 0]);
      sp.add(seg(sp.name, sp.origin, '+y', 3.4 - i * 0.35, 1, 2, { kind: 'spike', side: i % 2 ? 'fire' : 'frost' }));
      g.add(sp);
    }
    parent.add(g);
    parent = g;
    p = end(p, '+z', lens[i]);
  }
  for (const { s, side } of SIDES) {
    const blade = bone('blade_' + side, p, [4, s * 32, s * 10]);
    blade.add(seg('blade_' + side, p, '+z', 9, 5, 0.9, { kind: side === 'fire' ? 'blade' : 'crystal', side }));
    blade.add(seg('blade_tip_' + side, end(p, '+z', 9), '+z', 3, 2.6, 0.8, { kind: side === 'fire' ? 'blade' : 'crystal', side }));
    parent.add(blade);
  }
}

// ------------------------------------------------------------------------------------------------ stand on the ground
function lowestY(g) {
  let lo = Infinity;
  for (const c of bb.allCubes({ children: [g] })) {
    const m = c.world();
    for (const f of ['up', 'down']) for (const q of bb.faceCorners(c, f)) lo = Math.min(lo, bb.apply(m, q)[1]);
  }
  return lo;
}
const frontLow = Math.min(...feet.front.map(lowestY)), hindLow = Math.min(...feet.hind.map(lowestY));
for (const leg of feet.front) leg.shift([0, hindLow - frontLow, 0]);
const b = bb.bounds(root);
for (const k of root.children) k.shift([0, -b.lo[1], 0]);
console.log(`front feet adjusted by ${(hindLow - frontLow).toFixed(2)}; size ${b.hi.map((v, i) => (v - b.lo[i]).toFixed(1)).join(' x ')} (x y z)`);

module.exports = { root };
