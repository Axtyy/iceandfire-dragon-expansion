// Procedural painter for the hand-built dragon models: every texel is colored from where it lands on the posed
// model (its 3D position and facing), the body part it belongs to (cube tags) and the side's palette.
'use strict';

const lerp = (a, b, t) => a.map((v, i) => v + (b[i] - v) * Math.max(0, Math.min(1, t)));
const mulc = (c, k) => c.map(v => Math.max(0, Math.min(255, v * k)));
function hash(...n) {
  let h = 2166136261;
  for (const v of n) { h ^= Math.floor(v * 1000) | 0; h = Math.imul(h, 16777619); h ^= h >>> 13; }
  return ((h >>> 0) % 10000) / 10000;
}
const frac = v => v - Math.floor(v);

/** Palettes: dark, base, light, belly, accent, glow, horn base/tip, eye, pupil, membrane root/edge, vein. */
const PALETTES = {
  fire: {
    dark: [62, 10, 9], base: [150, 30, 22], light: [205, 70, 36], belly: [232, 168, 96], accent: [255, 132, 34], glow: [255, 214, 96],
    hornBase: [44, 30, 25], hornTip: [232, 214, 182], eye: [255, 206, 56], pupil: [40, 8, 0],
    memRoot: [120, 22, 18], memEdge: [236, 104, 42], vein: [70, 12, 10],
  },
  frost: {
    dark: [14, 32, 66], base: [38, 88, 156], light: [90, 158, 214], belly: [206, 232, 246], accent: [190, 244, 255], glow: [140, 250, 255],
    hornBase: [110, 190, 235], hornTip: [236, 252, 255], eye: [124, 250, 255], pupil: [8, 28, 48],
    memRoot: [36, 78, 140], memEdge: [176, 222, 248], vein: [18, 42, 84],
  },
};
const IVORY = [236, 228, 210];

/** Side of a texel: fixed for most parts; 'split' parts take the side of the world x (fire on -x). */
function sideOf(tags, world) {
  if (tags.side !== 'split') return { pal: PALETTES[tags.side], blend: tags.side === 'fire' ? 0 : 1 };
  const t = Math.max(0, Math.min(1, (world[0] + 0.7) / 1.4));
  return { mix: true, t };
}
function pick(tags, world, key) {
  const s = sideOf(tags, world);
  if (!s.mix) return s.pal[key];
  return lerp(PALETTES.fire[key], PALETTES.frost[key], s.t);
}
const isFire = (tags, world) => tags.side === 'fire' || (tags.side === 'split' && world[0] < 0);

/** paint(cube, face, local, world, normal, [fu, fv]) -> rgba or null (transparent) */
function paint(cube, face, local, world, n, fuv) {
  const tags = cube.tags || {};
  const kind = tags.kind || 'body';
  const size = cube.size();
  const fy = size[1] > 0 ? (local[1] - cube.from[1]) / size[1] : 0.5;   // 0 bottom .. 1 top of the box
  const grain = 0.93 + 0.14 * hash(Math.round(world[0] * 2), Math.round(world[1] * 2), Math.round(world[2] * 2));
  const fire = isFire(tags, world);
  let c;
  switch (kind) {
    case 'body': case 'neck': case 'tail': case 'head': case 'limb': {
      const up = n[1], dark = pick(tags, world, 'dark'), base = pick(tags, world, 'base'), light = pick(tags, world, 'light'), belly = pick(tags, world, 'belly');
      if (up > 0.6) {
        c = lerp(dark, base, 0.35);
        if (Math.abs(world[0]) < 0.9 && tags.side === 'split') c = mulc(dark, 0.7); // the spine line
      } else if (up < -0.55 && kind !== 'limb') {
        // Belly plates: lighter scutes with thin seams across the body.
        c = mulc(belly, frac((world[2] + world[1] * 0.3) / 2.3) < 0.18 ? 0.78 : 1.0);
      } else {
        // Flanks: dark along the back, the main color, light toward the belly.
        c = fy > 0.6 ? lerp(base, dark, (fy - 0.6) / 0.4) : lerp(lerp(belly, light, 0.45), base, fy / 0.6);
        if (kind === 'limb') c = lerp(dark, base, 0.55 + 0.25 * fy);
        // Scales: a diamond lattice of darker edges.
        const a = frac((world[2] + world[1]) * 0.42), b = frac((world[2] - world[1]) * 0.42);
        if (a < 0.14 || b < 0.14) c = mulc(c, 0.84);
        if (kind !== 'limb' && kind !== 'head') {
          if (fire) {
            // Flame tongues licking up from the belly line.
            const tongue = 0.2 + 0.32 * (Math.sin(world[2] * 0.75 + Math.sin(world[1] * 0.5) * 1.6) * 0.5 + 0.5);
            if (fy < tongue && up > -0.55) c = lerp(c, lerp(PALETTES.fire.glow, PALETTES.fire.accent, fy / tongue), 0.78);
          } else {
            // Frost: rime along the back and scattered ice glints.
            if (fy > 0.82) c = lerp(c, PALETTES.frost.belly, 0.45);
            const g = hash(Math.round(world[0] * 1.3), Math.round(world[1] * 1.3), Math.round(world[2] * 1.3));
            if (g < 0.05) c = lerp(c, [236, 252, 255], 0.9);
          }
        }
      }
      if (kind === 'head') {
        // Lighter jaw line and a darker mask around the eyes.
        if (fy < 0.3 && up > -0.55) c = lerp(c, pick(tags, world, 'belly'), 0.4);
      }
      c = mulc(c, grain);
      break;
    }
    case 'spike': case 'horn': {
      const pal = PALETTES[fire ? 'fire' : 'frost'];
      // Darker at the root, bone-pale toward the tip (along the box's longest axis).
      const axis = size.indexOf(Math.max(...size));
      let t = size[axis] > 0 ? (local[axis] - cube.from[axis]) / size[axis] : 0.5;
      if (axis === 2 && kind === 'horn') t = t; // horns grow toward +z from their root
      if (tags.tip) t = 0.5 + t * 0.5; else if (kind === 'horn' && axis === 2) t *= 0.55;
      c = lerp(fire ? pal.hornBase : lerp(pal.dark, pal.base, 0.5), fire ? pal.hornTip : pal.belly, t);
      if (frac(t * 6) < 0.12) c = mulc(c, 0.85); // growth rings
      c = mulc(c, grain);
      break;
    }
    case 'crystal': {
      // Ice crystal: pale cyan, brighter facet edges, a deeper core.
      const edge = Math.min(fuv[0], 1 - fuv[0], fuv[1], 1 - fuv[1]);
      c = edge < 0.18 ? [236, 252, 255] : lerp([108, 196, 240], [196, 240, 255], fuv[1] < 0.5 ? 1 - fuv[1] * 2 : (fuv[1] - 0.5) * 2);
      if (n[1] > 0.5) c = lerp(c, [255, 255, 255], 0.3);
      break;
    }
    case 'blade': {
      const edge = Math.min(fuv[0], 1 - fuv[0]);
      c = lerp(PALETTES.fire.dark, PALETTES.fire.accent, 1 - edge * 2);
      if (edge < 0.12) c = PALETTES.fire.glow;
      break;
    }
    case 'eye': {
      const pal = PALETTES[tags.side];
      c = Math.abs(fuv[0] - 0.5) < 0.14 ? pal.pupil : lerp(pal.eye, [255, 255, 255], fuv[1] < 0.3 ? 0.35 : 0);
      break;
    }
    case 'tooth': case 'claw':
      c = mulc(IVORY, 0.85 + 0.15 * (n[1] > 0 ? 1 : 0.6));
      break;
    case 'wingbone': {
      const pal = PALETTES[tags.side];
      c = mulc(lerp(pal.dark, pal.base, 0.45), grain);
      break;
    }
    case 'membrane': {
      const pal = PALETTES[tags.side];
      // t: 0 at the root of the bone, 1 at its tip; dv: 0 along the bone, 1 at the trailing edge.
      // (Measured from the box itself, so moving the model does not matter.)
      const x0 = tags.s > 0 ? cube.from[0] : cube.to[0];
      const t = Math.max(0, Math.min(1, (local[0] - x0) * tags.s / Math.max(1e-6, size[0])));
      const dv = Math.max(0, Math.min(1, (cube.to[1] - local[1]) / Math.max(1e-6, size[1])));
      let limit;
      if (tags.shape === 'tri') limit = 0.06 + 0.94 * t;                       // between this finger and the next
      else if (tags.shape === 'taper') limit = 1 - 0.8 * t;                    // arm to flank, narrowing toward the wrist
      else limit = 1;                                                          // last finger to the body
      // Scalloped trailing edge.
      limit -= 0.1 * Math.sin(Math.PI * frac(t * (tags.shape === 'tri' ? 1 : 2.5)));
      if (dv > limit) return null;
      c = lerp(pal.memRoot, pal.memEdge, Math.pow(dv / Math.max(0.05, limit), 1.3));
      // Veins fanning from the bone.
      const vein = frac(t * 7 + dv * 1.5);
      if (vein < 0.06) c = lerp(c, pal.vein, 0.55);
      if (dv > limit - 0.06) c = mulc(c, 0.75); // darker rim
      c = mulc(c, 0.96 + 0.08 * hash(Math.round(local[0] * 2), Math.round(local[1] * 2)));
      break;
    }
    default:
      c = [200, 0, 200];
  }
  return [c[0], c[1], c[2], 255];
}

module.exports = { paint, PALETTES };
