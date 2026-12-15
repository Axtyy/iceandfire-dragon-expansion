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
  starfall: ['nebula', 'comet', 'meteor', 'eventide'], twinfang: ['solstice', 'equinox', 'ashrime', 'aurora'],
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

function expand(parts) {
  const out = [];
  for (const p of parts) {
    const base = Object.assign({ rotation: [0, 0, 0], inflate: 0, glow: false, sway: null }, p);
    if (!p.mirror) { out.push(base); continue; }
    out.push(Object.assign({}, base, { name: p.name + '_r' }));
    const [x, y, z, w, h, d] = base.box;
    out.push(Object.assign({}, base, {
      name: p.name + '_l', pivot: [-base.pivot[0], base.pivot[1], base.pivot[2]], box: [-(x + w), y, z, w, h, d],
      rotation: [base.rotation[0], -base.rotation[1], -base.rotation[2]],
      sway: base.sway ? [base.sway[0], base.sway[0] === 0 ? base.sway[1] : -base.sway[1], base.sway[2]] : null,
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
const STYLES = {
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
    const skin = bb.decodePNG(fs.readFileSync(path.join(ASSETS, 'textures', 'models', 'dragon', id, `${color}_4.png`)));
    const dorsal = average(skin, bu + bd, bv, bw, bd), belly = average(skin, bu + bd + bw, bv, bw, bd);
    const membrane = average(skin, 54, 91, 18, 33);
    const pal = Object.assign({
      dark: mulc(dorsal, 0.8), finRoot: lerp(dorsal, membrane, 0.5), finEdge: lerp(belly, [255, 255, 255], 0.25),
      finRib: mulc(dorsal, 0.75), finRim: lerp(belly, [255, 255, 255], 0.45),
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
    parts: parts.map(p => ({ name: p.name, bone: p.bone, pivot: p.pivot, rotation: p.rotation, box: p.box, uv: p.uv, inflate: p.inflate, glow: p.glow, sway: p.sway })),
  };
  fs.mkdirSync(path.join(ASSETS, 'dragon_parts'), { recursive: true });
  fs.writeFileSync(path.join(ASSETS, 'dragon_parts', id + '.json'), JSON.stringify(out, null, 1) + '\n');
  console.log(`${id}: ${parts.length} parts, ${size}x${size} UV, ${COLORS[id].length} color(s)`);
}

const ids = process.argv.slice(2).length ? process.argv.slice(2) : fs.readdirSync(path.join(__dirname, 'parts')).map(f => f.replace('.json', ''));
ids.forEach(build);
