// Builds the signature parts that are drawn on top of Ice and Fire's dragon model (fins, tendrils, crowns...).
// Reads tools/models/parts/<element>.json, mirrors left/right pairs, packs a box-UV layout, paints one texture
// (and a glow texture) per color variant from that variant's own skin colors, and writes
// assets/iafexpansion/dragon_parts/<element>.json for DragonPartsLayer.
// Usage: node tools/models/parts.js [element ...]
'use strict';
const fs = require('fs');
const path = require('path');
const bb = require('./bb');

const ROOT = path.join(__dirname, '..', '..');
const ASSETS = path.join(ROOT, 'src', 'main', 'resources', 'assets', 'iafexpansion');
const COLORS = {
  tide: ['abyssal', 'kelp', 'reef', 'brine'], echo: ['sculk', 'shrieker', 'hollow', 'ash'], aurum: ['gilded'],
  blossom: ['rose', 'coral', 'lilac', 'pearl'], dune: ['ochre', 'umber', 'dunegold', 'rust'], cinder: ['crimson', 'warped', 'basalt', 'obsidian'],
  tempest: ['slate', 'dawn', 'dusk', 'cloud'], eclipse: ['umbra', 'moonlit', 'nightshade', 'starless'], matrix: ['code', 'amber', 'cyan', 'static'],
  starfall: ['nebula', 'comet', 'meteor', 'eventide'], twinfang: ['solstice', 'equinox', 'ashrime', 'aurora'], black_frost: ['black_frost'],
};
const S = 2; // texture pixels per model unit, like the dragon skins

const lerp = (a, b, t) => a.map((v, i) => v + (b[i] - v) * Math.max(0, Math.min(1, t)));
const mulc = (c, k) => c.map(v => Math.max(0, Math.min(255, v * k)));
const frac = v => v - Math.floor(v);
function hash(a, b, c = 0) { let h = Math.imul(a * 374761393 + b * 668265263 + c * 2147483647, 1274126177); h ^= h >>> 13; return ((h >>> 0) % 1000) / 1000; }

/** Average color of a rectangle of a skin (UV units), ignoring transparent pixels. */
function average(img, x, y, w, h) {
  let r = 0, g = 0, b = 0, n = 0;
  for (let py = Math.floor(y * S); py < (y + h) * S; py++) for (let px = Math.floor(x * S); px < (x + w) * S; px++) {
    const o = (py * img.w + px) * 4;
    if (img.data[o + 3] < 128) continue;
    r += img.data[o]; g += img.data[o + 1]; b += img.data[o + 2]; n++;
  }
  return n ? [r / n, g / n, b / n] : [128, 128, 128];
}

/** Rotation matrix like ModelPart (Rz * Ry * Rx), degrees; model space is y-down. */
function rot(r) {
  const [x, y, z] = r.map(v => v * Math.PI / 180);
  const [cx, sx, cy, sy, cz, sz] = [Math.cos(x), Math.sin(x), Math.cos(y), Math.sin(y), Math.cos(z), Math.sin(z)];
  const X = [[1, 0, 0], [0, cx, -sx], [0, sx, cx]], Y = [[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]], Z = [[cz, -sz, 0], [sz, cz, 0], [0, 0, 1]];
  const m = (a, b) => a.map((row, i) => b[0].map((_, j) => row.reduce((acc, v, k) => acc + v * b[k][j], 0)));
  return m(Z, m(Y, X));
}
/** A chain is a bent horn or tendril: segments each pointing "up" (-y), placed end to end, thinning out. */
function chain(p) {
  const out = [];
  let pivot = p.pivot.slice(), w = p.w || 1;
  p.segments.forEach((sg, i) => {
    out.push(Object.assign({}, p, { name: p.name + i, pivot: pivot.slice(), rotation: sg.rot, box: [-w / 2, -sg.len, -w / 2, w, sg.len, w],
      segment: i, segments: p.segments.length }));
    const m = rot(sg.rot), v = [0, -sg.len * 0.92, 0];
    pivot = pivot.map((c, k) => c + m[k][0] * v[0] + m[k][1] * v[1] + m[k][2] * v[2]);
    w *= p.taper || 0.8;
  });
  return out;
}

function expand(raw) {
  const out = [];
  const parts = raw.flatMap(p => p.segments ? chain(p) : [p]);
  for (const p of parts) {
    const base = Object.assign({ rotation: [0, 0, 0], inflate: 0, glow: false, sway: null }, p);
    if (!p.mirror) { out.push(base); continue; }
    out.push(Object.assign({}, base, { name: p.name + '_r' }));
    const [x, y, z, w, h, d] = base.box;
    out.push(Object.assign({}, base, {
      name: p.name + '_l', pivot: [-base.pivot[0], base.pivot[1], base.pivot[2]], box: [-(x + w), y, z, w, h, d],
      rotation: [base.rotation[0], -base.rotation[1], -base.rotation[2]],
      sway: base.sway ? [base.sway[0], base.sway[0] === 0 ? base.sway[1] : -base.sway[1], base.sway[2]] : null,
      spin: base.spin ? [base.spin[0], base.spin[0] === 0 ? base.spin[1] : -base.spin[1]] : undefined,
    }));
  }
  return out;
}

/** Vanilla box UV faces (float sizes, as ModelPart uses), each with its kind. */
function faces(p) {
  const [, , , w, h, d] = p.box, [u, v] = p.uv;
  return [
    { kind: 'top', x: u + d, y: v, w, h: d }, { kind: 'bottom', x: u + d + w, y: v, w, h: d },
    { kind: 'side', x: u, y: v + d, w: d, h }, { kind: 'front', x: u + d, y: v + d, w, h },
    { kind: 'side', x: u + d + w, y: v + d, w: d, h }, { kind: 'back', x: u + 2 * d + w, y: v + d, w, h },
  ];
}

/** Paint styles: (part, face, fu, fv, palette) -> {c: rgb or null, glow: rgb or null} */
const flat = p => p.box[3] === 0 || p.box[4] === 0 || p.box[5] === 0;
/** For flat parts: position along the part's length (0..1) and across it. */
const along = (f, fu, fv) => f.w >= f.h ? [fu, fv] : [fv, fu];
const leaf = (a, c, power) => Math.abs(c - 0.5) <= 0.5 * Math.pow(Math.max(0, Math.sin(Math.PI * Math.min(1, Math.max(0, a)))), power);
/** 0 at a chain's base, 1 at its tip (for coloring tapered horns). */
const chainT = (p, fv, f) => {
  const local = f.kind === 'top' ? 0 : f.kind === 'bottom' ? 1 : fv;   // within this segment, 0 = its tip end
  const n = p.segments || 1, i = p.segment || 0;
  return (i + (1 - local)) / n;
};

const STYLES = {
  petal(p, f, fu, fv, pal) {
    const [a, c] = along(f, fu, fv);
    if (flat(p) && !leaf(a, c, 0.45)) return { c: null };
    let col = lerp(pal.petalBase, pal.petalTip, Math.abs(a - 0.5) * 2 > 0.5 ? 0.3 : 1 - Math.abs(a - 0.5));
    if (Math.abs(c - 0.5) < 0.05) col = lerp(col, [255, 255, 255], 0.35);
    return { c: col };
  },
  leaf(p, f, fu, fv) {
    const [a, c] = along(f, fu, fv);
    if (flat(p) && !leaf(a, c, 0.55)) return { c: null };
    let col = lerp([46, 120, 52], [130, 200, 90], Math.abs(c - 0.5) * 2);
    if (Math.abs(c - 0.5) < 0.06) col = [200, 230, 150];
    if (frac(a * 6 + Math.abs(c - 0.5) * 2) < 0.1) col = mulc(col, 0.85);
    return { c: col };
  },
  blossom(p, f, fu, fv, pal) {
    if (f.kind === 'top') {
      const dx = fu - 0.5, dy = fv - 0.5, r = Math.hypot(dx, dy), ang = Math.atan2(dy, dx);
      if (r < 0.16) return { c: [255, 214, 80] };
      const petal = 0.32 + 0.18 * Math.cos(ang * 5);
      return { c: r < petal ? lerp(pal.petalTip, pal.petalBase, r / petal) : lerp(pal.petalBase, [60, 120, 60], 0.5) };
    }
    return { c: fv < 0.5 ? pal.petalBase : lerp([60, 120, 60], [40, 90, 44], fv) };
  },
  sail(p, f, fu, fv, pal) {
    const hb = 1 - fv;
    const profile = 0.35 + 0.65 * Math.pow(Math.sin(Math.PI * fu), 0.5);
    if (f.kind === 'side' && hb > profile) return { c: null };
    let col = lerp(pal.sailBase, pal.sailTip, hb / profile);
    if (frac(fu * 7) < 0.1) col = mulc(pal.sailBase, 0.6);           // spines
    if (frac(hb * 4 + 0.3) < 0.12) col = lerp(col, pal.sailBand, 0.7);  // desert bands
    if (hb > profile - 0.07) col = mulc(col, 0.75);
    return { c: col };
  },
  horn(p, f, fu, fv, pal) {
    const t = chainT(p, fv, f);
    let col = lerp(pal.hornBase, pal.hornTip, t);
    if (frac(t * 5) < 0.1) col = mulc(col, 0.82);
    return { c: col };
  },
  rock(p, f, fu, fv) {
    // Basalt with glowing lava cracks; the upper faces glow hottest.
    const crack = Math.abs(Math.sin(fu * 9 + fv * 5 + (f.x | 0))) < 0.16 || Math.abs(Math.sin(fv * 11 - fu * 3)) < 0.1;
    if (f.kind === 'top' && Math.hypot(fu - 0.5, fv - 0.5) < 0.3) return { c: [255, 150, 40], glow: [255, 110, 20] };
    if (crack) return { c: [255, 120, 30], glow: [230, 80, 10] };
    return { c: lerp([46, 40, 44], [24, 20, 24], fv) };
  },
  feather(p, f, fu, fv, pal) {
    const [a, c] = along(f, fu, fv);
    if (flat(p) && !leaf(a, c, 0.35)) return { c: null };
    let col = lerp(pal.featherBase, [250, 252, 255], 1 - Math.abs(c - 0.5) * 1.6);
    if (Math.min(a, 1 - a) < 0.14) col = mulc(pal.featherBase, 0.55);        // dark tips
    const shaft = Math.abs(c - 0.5) < 0.05;
    if (shaft) return { c: [255, 236, 120], glow: [200, 170, 40] };          // lightning shaft
    if (frac(c * 9 + a * 2) < 0.12) col = mulc(col, 0.88);                   // barbs
    return { c: col };
  },
  wisp(p, f, fu, fv) {
    const [a, c] = along(f, fu, fv);
    if (flat(p) && !leaf(a, c, 0.8)) return { c: null };
    const star = hash(Math.floor(fu * 12), Math.floor(fv * 12), 5) < 0.06;
    return star ? { c: [230, 220, 255], glow: [120, 100, 180] } : { c: lerp([30, 16, 50], [70, 40, 110], Math.abs(c - 0.5) * 2) };
  },
  moon(p, f, fu, fv) {
    const t = chainT(p, fv, f);
    const col = lerp([150, 140, 200], [236, 236, 255], t);
    return { c: col, glow: mulc(col, 0.35) };
  },
  code(p, f, fu, fv) {
    const col = Math.floor(fu * 6), drop = frac(fv * 2 + hash(col, f.x | 0, 3) * 2);
    const lit = drop < 0.35;
    return lit ? { c: lerp([180, 255, 190], [40, 200, 80], drop / 0.35), glow: lerp([120, 255, 140], [10, 120, 40], drop / 0.35) } : { c: [8, 20, 10] };
  },
  crystal(p, f, fu, fv) {
    const t = p.segments ? chainT(p, fv, f) : 1 - fv;
    const edge = Math.min(fu, 1 - fu);
    let col = lerp([110, 70, 200], [220, 200, 255], t);
    if (edge < 0.18) col = lerp(col, [255, 255, 255], 0.5);
    return { c: col, glow: t > 0.55 ? mulc(col, 0.6) : null };
  },
  star(p, f, fu, fv) {
    const r = Math.hypot(fu - 0.5, fv - 0.5);
    const col = lerp([255, 255, 230], [255, 210, 120], r * 2);
    return { c: col, glow: mulc(col, 0.8) };
  },
  icicle(p, f, fu, fv) {
    const t = p.segments ? chainT(p, fv, f) : (p.box[1] >= 0 ? fv : 1 - fv);  // hanging icicles grow downward
    let col = lerp([150, 210, 240], [235, 250, 255], t);
    if (fu < 0.25) col = lerp(col, [255, 255, 255], 0.5);
    return { c: col, glow: t > 0.6 ? [60, 150, 190] : null };
  },
  bone(p, f, fu, fv) {
    let col = lerp([226, 218, 196], [170, 160, 140], Math.abs(fu - 0.5) * 2);
    if (frac(fv * 3) < 0.08) col = mulc(col, 0.85);
    return { c: col };
  },
  flame(p, f, fu, fv) {
    const [a, c] = along(f, fu, fv);
    if (flat(p) && !leaf(a, c, 0.5)) return { c: null };
    const t = flat(p) ? 1 - Math.abs(c - 0.5) * 2 : 1 - fv;
    const col = lerp([200, 40, 10], [255, 230, 120], t);
    return { c: col, glow: t > 0.4 ? mulc(col, 0.7) : null };
  },
  frostcrystal(p, f, fu, fv) {
    const [a, c] = along(f, fu, fv);
    if (flat(p) && !leaf(a, c, 0.5)) return { c: null };
    const t = flat(p) ? 1 - Math.abs(c - 0.5) * 2 : 1 - fv;
    let col = lerp([60, 140, 220], [230, 250, 255], t);
    if (Math.min(fu, 1 - fu) < 0.15) col = lerp(col, [255, 255, 255], 0.5);
    return { c: col, glow: t > 0.6 ? [70, 170, 220] : null };
  },
  fin(p, f, fu, fv, pal) {
    // Arched, scalloped fin: base along the bottom edge of its side faces, ribs fanning up.
    const hb = 1 - fv;
    let profile = 0.3 + 0.7 * Math.pow(Math.sin(Math.PI * fu), 0.7);
    profile *= 1 - 0.1 * Math.abs(Math.sin(fu * Math.PI * 3));
    if (f.kind === 'side' && hb > profile) return { c: null };
    let c = lerp(pal.finRoot, pal.finEdge, hb / Math.max(0.1, profile));
    if (frac(fu * 6 + hb * 0.4) < 0.12) c = lerp(c, pal.finRib, 0.7);
    if (hb > profile - 0.09) c = lerp(c, pal.finRim, 0.6);
    return { c };
  },
  tendril(p, f, fu, fv, pal) {
    // Sculk tendril: dark at the root, bright glowing tip; fv 0 is the tip (top of a box pointing up).
    const t = f.kind === 'top' ? 0 : f.kind === 'bottom' ? 1 : fv;
    const tip = t < 0.32;
    let c = tip ? lerp([120, 250, 255], [30, 200, 215], t / 0.32) : lerp(pal.dark, mulc(pal.dark, 0.6), (t - 0.32) / 0.68);
    if (!tip && frac(t * 5) < 0.15) c = lerp(c, [30, 200, 210], 0.6);
    return { c, glow: tip ? lerp([60, 210, 225], [10, 120, 140], t / 0.32) : null };
  },
  sculk(p, f, fu, fv, pal) {
    // Sculk sensor pod: dark body, a glowing ring and speckles on top.
    if (f.kind === 'top') {
      const r = Math.hypot(fu - 0.5, fv - 0.5);
      if (r > 0.28 && r < 0.42) return { c: [40, 230, 240], glow: [20, 190, 210] };
      if (r <= 0.28) return { c: [8, 30, 34] };
    }
    const sp = hash(Math.floor(fu * 8), Math.floor(fv * 8), f.x | 0) < 0.12;
    return { c: sp ? [50, 210, 220] : lerp(pal.dark, [6, 36, 42], 0.6), glow: sp ? [10, 120, 130] : null };
  },
  gold(p, f, fu, fv, pal) {
    // Polished gold: bright toward the tip, darker rings, a highlight down one edge.
    const t = f.kind === 'top' ? 0 : f.kind === 'bottom' ? 1 : fv;
    let c = lerp([255, 236, 140], [176, 112, 18], t);
    if (frac(t * 4) < 0.1) c = mulc(c, 0.78);
    if (fu < 0.2 && f.kind !== 'top') c = lerp(c, [255, 252, 210], 0.55);
    if (f.kind === 'front' || f.kind === 'back') c = mulc(c, 0.92);
    return { c };
  },
  gem(p, f, fu, fv) {
    const edge = Math.min(fu, 1 - fu, fv, 1 - fv);
    const c = edge < 0.2 ? [255, 120, 140] : lerp([230, 30, 60], [120, 0, 24], fv);
    return { c, glow: mulc(c, 0.55) };
  },
};

function build(id) {
  const src = JSON.parse(fs.readFileSync(path.join(__dirname, 'parts', id + '.json'), 'utf8'));
  const parts = expand(src.parts);
  // Pack: each net reserved with whole units plus a 1-unit gap so pixels never bleed between faces.
  const items = parts.map(p => { const [, , , w, h, d] = p.box; return { p, w: Math.ceil(2 * d + 2 * w) + 1, h: Math.ceil(d + h) + 1 }; })
    .sort((a, b) => b.h - a.h);
  let size = 16;
  for (; ; size *= 2) {
    let x = 0, y = 0, row = 0, ok = true;
    for (const it of items) {
      if (x + it.w > size) { x = 0; y += row; row = 0; }
      if (y + it.h > size || it.w > size) { ok = false; break; }
      it.p.uv = [x, y]; x += it.w; row = Math.max(row, it.h);
    }
    if (ok) break;
  }
  const uvLine = fs.readFileSync(path.join(ROOT, 'tools', 'dragon_uv', src.family + '.txt'), 'utf8').split('\n');
  const boxOf = name => { const l = uvLine.find(s => s.startsWith(name + ' ')).split(' '); return l.slice(2, 7).map(Number); };
  const [bu, bv, bw, , bd] = boxOf('BodyUpper');
  const anyGlow = parts.some(p => p.glow);
  for (const color of COLORS[id]) {
    const skin = bb.decodePNG(fs.readFileSync(path.join(ASSETS, 'textures', 'models', 'dragon', id, id === 'black_frost' ? 'black_frost.png' : `${color}_4.png`)));
    const dorsal = average(skin, bu + bd, bv, bw, bd), belly = average(skin, bu + bd + bw, bv, bw, bd);
    const membrane = average(skin, 54, 91, 18, 33);
    const pal = Object.assign({
      dark: mulc(dorsal, 0.8), finRoot: lerp(dorsal, membrane, 0.5), finEdge: lerp(belly, [255, 255, 255], 0.25),
      finRib: mulc(dorsal, 0.75), finRim: lerp(belly, [255, 255, 255], 0.45),
      petalBase: lerp(dorsal, membrane, 0.4), petalTip: lerp(belly, [255, 255, 255], 0.45),
      sailBase: mulc(dorsal, 0.9), sailTip: lerp(belly, [255, 245, 220], 0.3), sailBand: mulc(dorsal, 0.55),
      hornBase: mulc(dorsal, 0.6), hornTip: lerp(belly, [255, 250, 230], 0.5),
      featherBase: lerp(dorsal, [200, 210, 225], 0.5),
    }, src.palette || {});
    // Per-element tints mix with this variant's colors so every variant keeps its own look.
    if (src.tint) for (const [k, v] of Object.entries(src.tint)) pal[k] = lerp(pal[k], v.slice(0, 3), v[3]);
    const img = bb.newImage(size * S, size * S), glow = bb.newImage(size * S, size * S);
    for (const p of parts) {
      const style = STYLES[p.paint];
      for (const f of faces(p)) {
        if (f.w <= 0 || f.h <= 0) continue;
        for (let py = Math.floor(f.y * S); py < Math.ceil((f.y + f.h) * S); py++) {
          for (let px = Math.floor(f.x * S); px < Math.ceil((f.x + f.w) * S); px++) {
            const fu = Math.max(0, Math.min(1, ((px + 0.5) / S - f.x) / f.w)), fv = Math.max(0, Math.min(1, ((py + 0.5) / S - f.y) / f.h));
            const r = style(p, f, fu, fv, pal);
            if (!r.c) continue;
            const o = (py * img.w + px) * 4, n = 0.94 + 0.12 * hash(px, py, 7);
            img.data[o] = r.c[0] * n; img.data[o + 1] = r.c[1] * n; img.data[o + 2] = r.c[2] * n; img.data[o + 3] = 255;
            if (r.glow && p.glow) { glow.data[o] = r.glow[0]; glow.data[o + 1] = r.glow[1]; glow.data[o + 2] = r.glow[2]; glow.data[o + 3] = 255; }
          }
        }
      }
    }
    const dir = path.join(ASSETS, 'textures', 'models', 'dragon', id);
    fs.writeFileSync(path.join(dir, `parts_${color}.png`), bb.encodePNG(img));
    if (anyGlow) fs.writeFileSync(path.join(dir, `parts_${color}_glow.png`), bb.encodePNG(glow));
  }
  const out = {
    comment: `Generated by tools/models/parts.js from tools/models/parts/${id}.json`,
    texture_size: [size, size], glow: anyGlow,
    parts: parts.map(p => ({ name: p.name, bone: p.bone, pivot: p.pivot, rotation: p.rotation, box: p.box, uv: p.uv, inflate: p.inflate, glow: p.glow, sway: p.sway, spin: p.spin || null })),
  };
  fs.mkdirSync(path.join(ASSETS, 'dragon_parts'), { recursive: true });
  fs.writeFileSync(path.join(ASSETS, 'dragon_parts', id + '.json'), JSON.stringify(out, null, 1) + '\n');
  console.log(`${id}: ${parts.length} parts, ${size}x${size} UV, ${COLORS[id].length} color(s)`);
}

const ids = process.argv.slice(2).length ? process.argv.slice(2) : fs.readdirSync(path.join(__dirname, 'parts')).filter(f => f.endsWith('.json')).map(f => f.replace('.json', ''));
ids.forEach(build);
