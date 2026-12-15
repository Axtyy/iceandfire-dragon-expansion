// Small toolkit for building, painting and rendering Blockbench (.bbmodel) entity models without Blockbench.
// Conventions follow Blockbench's own source: box UV layout, three.js box face vertex order, ZYX Euler order
// (matrix = Rz * Ry * Rx) applied around each element's and group's origin, -Z is the model's front.
'use strict';
const fs = require('fs');
const zlib = require('zlib');
const crypto = require('crypto');

// ------------------------------------------------------------------------------------------------ PNG
const CRC = (() => {
  const t = new Int32Array(256);
  for (let n = 0; n < 256; n++) { let c = n; for (let k = 0; k < 8; k++) c = c & 1 ? 0xEDB88320 ^ (c >>> 1) : c >>> 1; t[n] = c; }
  return t;
})();
function crc32(buf) { let c = -1; for (const b of buf) c = CRC[(c ^ b) & 255] ^ (c >>> 8); return (c ^ -1) >>> 0; }
function chunk(type, data) {
  const len = Buffer.alloc(4); len.writeUInt32BE(data.length);
  const td = Buffer.concat([Buffer.from(type), data]);
  const crc = Buffer.alloc(4); crc.writeUInt32BE(crc32(td));
  return Buffer.concat([len, td, crc]);
}
/** img = {w, h, data: Uint8ClampedArray RGBA} */
function encodePNG(img) {
  const ihdr = Buffer.alloc(13);
  ihdr.writeUInt32BE(img.w, 0); ihdr.writeUInt32BE(img.h, 4); ihdr[8] = 8; ihdr[9] = 6;
  const raw = Buffer.alloc((img.w * 4 + 1) * img.h);
  for (let y = 0; y < img.h; y++) Buffer.from(img.data.buffer, img.data.byteOffset + y * img.w * 4, img.w * 4).copy(raw, y * (img.w * 4 + 1) + 1);
  return Buffer.concat([Buffer.from([137, 80, 78, 71, 13, 10, 26, 10]), chunk('IHDR', ihdr), chunk('IDAT', zlib.deflateSync(raw, { level: 9 })), chunk('IEND', Buffer.alloc(0))]);
}
function decodePNG(buf) {
  let p = 8, w, h, ct, idat = [];
  while (p < buf.length) {
    const len = buf.readUInt32BE(p), type = buf.toString('ascii', p + 4, p + 8), d = buf.subarray(p + 8, p + 8 + len);
    if (type === 'IHDR') { w = d.readUInt32BE(0); h = d.readUInt32BE(4); ct = d[9]; if (d[8] !== 8 || (ct !== 6 && ct !== 2)) throw new Error('only 8-bit RGB/RGBA PNGs'); }
    if (type === 'IDAT') idat.push(d);
    p += 12 + len;
  }
  const bpp = ct === 6 ? 4 : 3, stride = w * bpp, raw = zlib.inflateSync(Buffer.concat(idat)), out = new Uint8ClampedArray(w * h * 4);
  const cur = Buffer.alloc(stride), prev = Buffer.alloc(stride);
  for (let y = 0; y < h; y++) {
    const f = raw[y * (stride + 1)], line = raw.subarray(y * (stride + 1) + 1, (y + 1) * (stride + 1));
    for (let i = 0; i < stride; i++) {
      const a = i >= bpp ? cur[i - bpp] : 0, b = prev[i], c = i >= bpp ? prev[i - bpp] : 0;
      let v = line[i];
      if (f === 1) v += a; else if (f === 2) v += b; else if (f === 3) v += (a + b) >> 1;
      else if (f === 4) { const pa = Math.abs(b - c), pb = Math.abs(a - c), pc = Math.abs(a + b - 2 * c); v += pa <= pb && pa <= pc ? a : pb <= pc ? b : c; }
      cur[i] = v & 255;
    }
    for (let x = 0; x < w; x++) for (let k = 0; k < 4; k++) out[(y * w + x) * 4 + k] = k < bpp ? cur[x * bpp + k] : 255;
    cur.copy(prev);
  }
  return { w, h, data: out };
}
const newImage = (w, h) => ({ w, h, data: new Uint8ClampedArray(w * h * 4) });

// ------------------------------------------------------------------------------------------------ math
const D2R = Math.PI / 180;
/** 4x4 column-major-free: we use row-major arrays of 12 numbers [r00 r01 r02 tx, r10 ... ] */
const I = () => [1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0];
function mul(a, b) {
  const r = new Array(12);
  for (let i = 0; i < 3; i++) {
    for (let j = 0; j < 3; j++) r[i * 4 + j] = a[i * 4] * b[j] + a[i * 4 + 1] * b[4 + j] + a[i * 4 + 2] * b[8 + j];
    r[i * 4 + 3] = a[i * 4] * b[3] + a[i * 4 + 1] * b[7] + a[i * 4 + 2] * b[11] + a[i * 4 + 3];
  }
  return r;
}
function rotZYX(rx, ry, rz) {
  const [cx, sx, cy, sy, cz, sz] = [Math.cos(rx * D2R), Math.sin(rx * D2R), Math.cos(ry * D2R), Math.sin(ry * D2R), Math.cos(rz * D2R), Math.sin(rz * D2R)];
  const X = [1, 0, 0, 0, 0, cx, -sx, 0, 0, sx, cx, 0];
  const Y = [cy, 0, sy, 0, 0, 1, 0, 0, -sy, 0, cy, 0];
  const Z = [cz, -sz, 0, 0, sz, cz, 0, 0, 0, 0, 1, 0];
  return mul(Z, mul(Y, X));
}
const T = (x, y, z) => [1, 0, 0, x, 0, 1, 0, y, 0, 0, 1, z];
/** Rotation r (degrees) around origin o. */
const pivot = (o, r) => (r && (r[0] || r[1] || r[2])) ? mul(T(o[0], o[1], o[2]), mul(rotZYX(r[0], r[1], r[2]), T(-o[0], -o[1], -o[2]))) : I();
const apply = (m, p) => [m[0] * p[0] + m[1] * p[1] + m[2] * p[2] + m[3], m[4] * p[0] + m[5] * p[1] + m[6] * p[2] + m[7], m[8] * p[0] + m[9] * p[1] + m[10] * p[2] + m[11]];
const applyDir = (m, p) => [m[0] * p[0] + m[1] * p[1] + m[2] * p[2], m[4] * p[0] + m[5] * p[1] + m[6] * p[2], m[8] * p[0] + m[9] * p[1] + m[10] * p[2]];
const norm = v => { const l = Math.hypot(...v) || 1; return v.map(c => c / l); };
const sub = (a, b) => [a[0] - b[0], a[1] - b[1], a[2] - b[2]];
const cross = (a, b) => [a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]];
const dot = (a, b) => a[0] * b[0] + a[1] * b[1] + a[2] * b[2];

// ------------------------------------------------------------------------------------------------ model
const uuid = () => { const b = crypto.randomBytes(16); b[6] = (b[6] & 15) | 64; b[8] = (b[8] & 63) | 128; const h = b.toString('hex'); return `${h.slice(0, 8)}-${h.slice(8, 12)}-${h.slice(12, 16)}-${h.slice(16, 20)}-${h.slice(20)}`; };

class Group {
  constructor(name, origin, rotation = [0, 0, 0]) { Object.assign(this, { name, origin, rotation, children: [], parent: null, uuid: uuid() }); }
  add(...kids) { for (const k of kids) { k.parent = this; this.children.push(k); } return this; }
  /** Moves this group and everything in it. */
  shift(d) {
    this.origin = this.origin.map((v, i) => v + d[i]);
    for (const k of this.children) k.shift(d);
  }
  world() { const own = pivot(this.origin, this.rotation); return this.parent ? mul(this.parent.world(), own) : own; }
}
class Cube {
  /** from/to may be given in any order; tags is free paint metadata. */
  constructor(name, a, b, opts = {}) {
    const from = a.map((v, i) => Math.min(v, b[i])), to = a.map((v, i) => Math.max(v, b[i]));
    Object.assign(this, { name, from, to, origin: opts.origin || from.map((v, i) => (v + to[i]) / 2), rotation: opts.rotation || [0, 0, 0],
      inflate: opts.inflate || 0, tags: opts.tags || {}, parent: null, uuid: uuid(), uv: [0, 0] });
  }
  shift(d) { this.from = this.from.map((v, i) => v + d[i]); this.to = this.to.map((v, i) => v + d[i]); this.origin = this.origin.map((v, i) => v + d[i]); }
  size() { return this.to.map((v, i) => v - this.from[i]); }
  world() { const own = pivot(this.origin, this.rotation); return this.parent ? mul(this.parent.world(), own) : own; }
  /** Box UV sizes are rounded up, as Blockbench does. */
  uvSize() { const s = this.size(); return s.map(v => Math.ceil(v - 1e-6)); }
  netSize() { const [w, h, d] = this.uvSize(); return [2 * d + 2 * w, d + h]; }
}

const FACES = ['east', 'west', 'up', 'down', 'south', 'north'];
/** Box UV rectangle of each face, [u1, v1, u2, v2] (u2 < u1 means mirrored), from Blockbench's updateUV. */
function faceUV(c) {
  const [w, h, d] = c.uvSize(), [U, V] = c.uv;
  const r = { east: [0, d, d, h], west: [d + w, d, d, h], up: [d + w, d, -w, -d], down: [d + 2 * w, 0, -w, d], south: [2 * d + w, d, w, h], north: [d, d, w, h] };
  const out = {};
  for (const f of FACES) { const [x, y, sx, sy] = r[f]; out[f] = [U + x, V + y, U + x + sx, V + y + sy]; }
  return out;
}
/**
 * The four corners of a face in element space (before rotation), in three.js BoxGeometry order:
 * vertex 0 takes uv (u1, v1), 1 takes (u2, v1), 2 takes (u1, v2), 3 takes (u2, v2).
 */
function faceCorners(c, face) {
  let [x0, y0, z0] = c.from, [x1, y1, z1] = c.to;
  const k = c.inflate; x0 -= k; y0 -= k; z0 -= k; x1 += k; y1 += k; z1 += k;
  switch (face) {
    case 'east': return [[x1, y1, z1], [x1, y1, z0], [x1, y0, z1], [x1, y0, z0]];
    case 'west': return [[x0, y1, z0], [x0, y1, z1], [x0, y0, z0], [x0, y0, z1]];
    case 'up': return [[x0, y1, z0], [x1, y1, z0], [x0, y1, z1], [x1, y1, z1]];
    case 'down': return [[x0, y0, z1], [x1, y0, z1], [x0, y0, z0], [x1, y0, z0]];
    case 'south': return [[x0, y1, z1], [x1, y1, z1], [x0, y0, z1], [x1, y0, z1]];
    case 'north': return [[x1, y1, z0], [x0, y1, z0], [x1, y0, z0], [x0, y0, z0]];
  }
}
const FACE_NORMAL = { east: [1, 0, 0], west: [-1, 0, 0], up: [0, 1, 0], down: [0, -1, 0], south: [0, 0, 1], north: [0, 0, -1] };

function allCubes(root) { const out = []; (function walk(n) { for (const k of n.children) k instanceof Group ? walk(k) : out.push(k); })(root); return out; }

/** Shelf-packs every cube's box UV net into a square UV space; returns its size. */
function packUV(cubes) {
  const items = cubes.map(c => ({ c, s: c.netSize() })).sort((a, b) => b.s[1] - a.s[1] || b.s[0] - a.s[0]);
  for (let size = 64; size <= 4096; size *= 2) {
    let x = 0, y = 0, row = 0, ok = true;
    for (const it of items) {
      const [w, h] = it.s;
      if (w > size) { ok = false; break; }
      if (x + w > size) { x = 0; y += row; row = 0; }
      if (y + h > size) { ok = false; break; }
      it.c.uv = [x, y]; x += w; row = Math.max(row, h);
    }
    if (ok) return size;
  }
  throw new Error('UV space too large');
}

/** Paints a texture: paint(cube, face, localPoint, worldPoint, worldNormal, uvPoint) -> [r,g,b,a] or null. */
function paintTexture(root, uvSize, pxPerUnit, paint) {
  const img = newImage(uvSize * pxPerUnit, uvSize * pxPerUnit);
  for (const c of allCubes(root)) {
    const m = c.world(), uvs = faceUV(c);
    for (const f of FACES) {
      const [u1, v1, u2, v2] = uvs[f];
      if (u1 === u2 || v1 === v2) continue;
      const corners = faceCorners(c, f), n = norm(applyDir(m, FACE_NORMAL[f]));
      const [ua, ub] = [Math.min(u1, u2), Math.max(u1, u2)], [va, vb] = [Math.min(v1, v2), Math.max(v1, v2)];
      for (let py = Math.round(va * pxPerUnit); py < Math.round(vb * pxPerUnit); py++) {
        for (let px = Math.round(ua * pxPerUnit); px < Math.round(ub * pxPerUnit); px++) {
          const u = (px + 0.5) / pxPerUnit, v = (py + 0.5) / pxPerUnit;
          const fu = (u - u1) / (u2 - u1), fv = (v - v1) / (v2 - v1);
          const top = corners[0].map((q, i) => q + (corners[1][i] - q) * fu), bot = corners[2].map((q, i) => q + (corners[3][i] - q) * fu);
          const local = top.map((q, i) => q + (bot[i] - q) * fv);
          const col = paint(c, f, local, apply(m, local), n, [fu, fv]);
          if (!col) continue;
          const o = (py * img.w + px) * 4;
          img.data[o] = col[0]; img.data[o + 1] = col[1]; img.data[o + 2] = col[2]; img.data[o + 3] = col.length > 3 ? col[3] : 255;
        }
      }
    }
  }
  return img;
}

/** Writes a .bbmodel (bedrock entity format, box UV) with the texture embedded. */
function writeBBModel(file, name, root, uvSize, texture) {
  const elements = [], outline = g => g.children.map(k => {
    if (k instanceof Group) {
      return { name: k.name, origin: k.origin, rotation: k.rotation, color: 0, uuid: k.uuid, export: true, mirror_uv: false, isOpen: false,
        locked: false, visibility: true, autouv: 0, children: outline(k) };
    }
    const uvs = faceUV(k), faces = {};
    for (const f of FACES) faces[f] = { uv: uvs[f], texture: 0 };
    elements.push({ name: k.name, box_uv: true, rescale: false, locked: false, render_order: 'default', allow_mirror_modeling: true,
      from: k.from, to: k.to, autouv: 0, color: 0, inflate: k.inflate, origin: k.origin, rotation: k.rotation, uv_offset: k.uv, faces, type: 'cube', uuid: k.uuid });
    return k.uuid;
  });
  const outliner = outline(root);
  const png = encodePNG(texture);
  const model = {
    meta: { format_version: '4.5', model_format: 'bedrock', box_uv: true },
    name, model_identifier: name, visible_box: [6, 4, 1.5], variable_placeholders: '', variable_placeholder_buttons: [], timeline_setups: [], unhandled_root_fields: {},
    resolution: { width: uvSize, height: uvSize },
    elements, outliner,
    textures: [{ path: '', name: name + '.png', folder: 'entity', namespace: '', id: '0', width: texture.w, height: texture.h, uv_width: uvSize, uv_height: uvSize,
      particle: false, use_as_default: false, layers_enabled: false, sync_to_project: '', render_mode: 'default', render_sides: 'auto', frame_time: 1,
      frame_order_type: 'loop', frame_order: '', frame_interpolate: false, visible: true, internal: true, saved: false, uuid: uuid(),
      source: 'data:image/png;base64,' + png.toString('base64') }],
  };
  fs.writeFileSync(file, JSON.stringify(model));
  return png;
}

/** Reads a .bbmodel back into Group/Cube objects plus its texture (to render exactly what was saved). */
function readBBModel(file) {
  const j = JSON.parse(fs.readFileSync(file, 'utf8'));
  const byId = new Map(j.elements.map(e => [e.uuid, e]));
  const build = (node, parent) => {
    if (typeof node === 'string') {
      const e = byId.get(node);
      const c = new Cube(e.name, e.from, e.to, { origin: e.origin, rotation: e.rotation || [0, 0, 0], inflate: e.inflate || 0 });
      c.uv = e.uv_offset || [0, 0];
      parent.add(c);
      return;
    }
    const g = new Group(node.name, node.origin, node.rotation || [0, 0, 0]);
    parent.add(g);
    for (const k of node.children || []) build(k, g);
  };
  const root = new Group('root', [0, 0, 0]);
  for (const n of j.outliner) build(n, root);
  const src = j.textures[0].source;
  const texture = decodePNG(Buffer.from(src.slice(src.indexOf(',') + 1), 'base64'));
  return { root, texture, uvSize: j.resolution.width };
}

// ------------------------------------------------------------------------------------------------ renderer
/**
 * Renders a model with perspective, a z-buffer, alpha cut-out and simple lighting, supersampled.
 * view = {eye, target, fov, width, height, ss, light, background(x,y) -> rgb, shadow: bool}
 */
function render(root, texture, uvSize, view) {
  const ss = view.ss || 2, W = view.width * ss, H = view.height * ss;
  const img = newImage(W, H), zbuf = new Float32Array(W * H).fill(Infinity);
  const bg = view.background || ((x, y) => { const t = y / H; return [168 - 70 * t, 196 - 60 * t, 236 - 60 * t]; });
  for (let y = 0; y < H; y++) for (let x = 0; x < W; x++) { const c = bg(x, y), o = (y * W + x) * 4; img.data[o] = c[0]; img.data[o + 1] = c[1]; img.data[o + 2] = c[2]; img.data[o + 3] = 255; }
  const fwd = norm(sub(view.target, view.eye)), right = norm(cross(fwd, [0, 1, 0])), up = cross(right, fwd);
  const f = 1 / Math.tan((view.fov || 40) * D2R / 2), aspect = W / H;
  const project = p => {
    const d = sub(p, view.eye), z = dot(d, fwd);
    return [W / 2 + (dot(d, right) * f / z) * (W / 2) / aspect, H / 2 - (dot(d, up) * f / z) * (H / 2), z];
  };
  const L = norm(view.light || [-0.4, 1, -0.6]);
  const cubes = allCubes(root);
  // Soft ground shadow (an ellipse under the model's footprint).
  if (view.shadow !== false) {
    let xs = [], zs = [], minY = Infinity;
    for (const c of cubes) { const m = c.world(); for (const p of faceCorners(c, 'up').concat(faceCorners(c, 'down'))) { const q = apply(m, p); xs.push(q[0]); zs.push(q[2]); minY = Math.min(minY, q[1]); } }
    const cx = (Math.min(...xs) + Math.max(...xs)) / 2, cz = (Math.min(...zs) + Math.max(...zs)) / 2;
    const rx = (Math.max(...xs) - Math.min(...xs)) * 0.42, rz = (Math.max(...zs) - Math.min(...zs)) * 0.42;
    for (let y = 0; y < H; y++) for (let x = 0; x < W; x++) {
      // Ray from the eye through the pixel, hitting the ground plane y = minY.
      const sx = (x - W / 2) / (W / 2) * aspect / f, sy = -(y - H / 2) / (H / 2) / f;
      const dir = [fwd[0] + right[0] * sx + up[0] * sy, fwd[1] + right[1] * sx + up[1] * sy, fwd[2] + right[2] * sx + up[2] * sy];
      if (dir[1] >= 0) continue;
      const t = (minY - view.eye[1]) / dir[1], gx = view.eye[0] + dir[0] * t, gz = view.eye[2] + dir[2] * t;
      const e = ((gx - cx) / rx) ** 2 + ((gz - cz) / rz) ** 2;
      if (e < 1.6) { const k = 1 - 0.38 * Math.max(0, 1 - e / 1.6), o = (y * W + x) * 4; for (let i = 0; i < 3; i++) img.data[o + i] *= k; }
    }
  }
  const tw = texture.w, th = texture.h, tpx = tw / uvSize;
  for (const c of cubes) {
    const m = c.world(), uvs = faceUV(c), s = c.size();
    const flat = s.some(v => v < 0.01);
    for (const face of FACES) {
      const [u1, v1, u2, v2] = uvs[face];
      if (Math.abs(u1 - u2) < 1e-9 || Math.abs(v1 - v2) < 1e-9) continue;
      const pts = faceCorners(c, face).map(p => apply(m, p));
      let n = norm(applyDir(m, FACE_NORMAL[face]));
      const toEye = norm(sub(view.eye, pts[0]));
      if (dot(n, toEye) < 0) { if (!flat) continue; n = n.map(v => -v); }
      const shade = Math.min(1.15, 0.5 + 0.62 * Math.max(0, dot(n, L)) + 0.12 * Math.max(0, n[1]));
      const P = pts.map(project);
      if (P.some(p => p[2] <= 0.1)) continue;
      const uv = [[u1, v1], [u2, v1], [u1, v2], [u2, v2]];
      for (const tri of [[0, 2, 1], [2, 3, 1]]) {
        const [a, b, d] = tri.map(i => P[i]), [ta, tb, td] = tri.map(i => uv[i]);
        const minX = Math.max(0, Math.floor(Math.min(a[0], b[0], d[0]))), maxX = Math.min(W - 1, Math.ceil(Math.max(a[0], b[0], d[0])));
        const minY = Math.max(0, Math.floor(Math.min(a[1], b[1], d[1]))), maxY = Math.min(H - 1, Math.ceil(Math.max(a[1], b[1], d[1])));
        const area = (b[0] - a[0]) * (d[1] - a[1]) - (b[1] - a[1]) * (d[0] - a[0]);
        if (Math.abs(area) < 1e-9) continue;
        for (let y = minY; y <= maxY; y++) for (let x = minX; x <= maxX; x++) {
          const px = x + 0.5, py = y + 0.5;
          let w0 = ((b[0] - px) * (d[1] - py) - (b[1] - py) * (d[0] - px)) / area;
          let w1 = ((d[0] - px) * (a[1] - py) - (d[1] - py) * (a[0] - px)) / area;
          let w2 = 1 - w0 - w1;
          if (w0 < -1e-6 || w1 < -1e-6 || w2 < -1e-6) continue;
          // Perspective-correct interpolation.
          const iz = w0 / a[2] + w1 / b[2] + w2 / d[2], z = 1 / iz;
          const o = y * W + x;
          if (z >= zbuf[o]) continue;
          const u = (w0 * ta[0] / a[2] + w1 * tb[0] / b[2] + w2 * td[0] / d[2]) * z;
          const v = (w0 * ta[1] / a[2] + w1 * tb[1] / b[2] + w2 * td[1] / d[2]) * z;
          const tx = Math.min(tw - 1, Math.max(0, Math.floor(u * tpx))), ty = Math.min(th - 1, Math.max(0, Math.floor(v * tpx)));
          const ti = (ty * tw + tx) * 4;
          if (texture.data[ti + 3] < 128) continue;
          zbuf[o] = z;
          const glow = view.glow && view.glow(texture.data[ti], texture.data[ti + 1], texture.data[ti + 2]);
          const k = glow ? 1 : shade;
          img.data[o * 4] = texture.data[ti] * k; img.data[o * 4 + 1] = texture.data[ti + 1] * k; img.data[o * 4 + 2] = texture.data[ti + 2] * k;
        }
      }
    }
  }
  // Downsample.
  const out = newImage(view.width, view.height);
  for (let y = 0; y < view.height; y++) for (let x = 0; x < view.width; x++) {
    const acc = [0, 0, 0];
    for (let j = 0; j < ss; j++) for (let i = 0; i < ss; i++) { const o = ((y * ss + j) * W + x * ss + i) * 4; acc[0] += img.data[o]; acc[1] += img.data[o + 1]; acc[2] += img.data[o + 2]; }
    const o = (y * view.width + x) * 4;
    out.data[o] = acc[0] / ss / ss; out.data[o + 1] = acc[1] / ss / ss; out.data[o + 2] = acc[2] / ss / ss; out.data[o + 3] = 255;
  }
  return out;
}

/** Bounding box of the posed model. */
function bounds(root) {
  const lo = [Infinity, Infinity, Infinity], hi = [-Infinity, -Infinity, -Infinity];
  for (const c of allCubes(root)) {
    const m = c.world();
    for (const f of ['up', 'down']) for (const p of faceCorners(c, f)) { const q = apply(m, p); for (let i = 0; i < 3; i++) { lo[i] = Math.min(lo[i], q[i]); hi[i] = Math.max(hi[i], q[i]); } }
  }
  return { lo, hi };
}

module.exports = { Group, Cube, FACES, faceUV, faceCorners, allCubes, packUV, paintTexture, writeBBModel, readBBModel, render, bounds,
  encodePNG, decodePNG, newImage, apply, mul, pivot, norm, sub, dot, cross };
