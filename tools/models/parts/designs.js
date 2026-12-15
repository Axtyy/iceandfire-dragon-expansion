// Writes the signature-part designs (tools/models/parts/<element>.json) for the dragons whose parts are easier to
// lay out with a little code (rows of spines, rings of petals...). Run: node tools/models/parts/designs.js
// Coordinates are bone-local model units of Ice and Fire's dragon model: y down, -z toward the head.
'use strict';
const fs = require('fs');
const path = require('path');
const out = (id, family, comment, parts, extra = {}) =>
  fs.writeFileSync(path.join(__dirname, id + '.json'), JSON.stringify(Object.assign({ family, comment, parts }, extra), null, 1) + '\n');

// Tops of the body bones (y) and their length along z, shared by all three families.
const SPINE = [['BodyUpper', -1.8, 0, 7], ['BodyLower', -1.5, 0, 7], ['Tail1', -2, 1, 6], ['Tail2', -1.6, 0.9, 8], ['Tail3', -1.3, 0.9, 9]];

// ------------------------------------------------------------------------------------------------ Blossom
{
  const parts = [];
  // A flower collar behind the head: petals fanning around the top and sides of the last neck bone.
  [[0, 0, -1.6], [26, 0.9, -1.5], [56, 1.5, -0.6], [88, 1.6, 0.6], [122, 1.4, 1.8]].forEach(([rz, x, y], i) => parts.push({
    name: 'collar' + i, bone: 'Neck3', pivot: [x, y, -6.3], rotation: [-30, 0, rz], box: [0, -6, -0.3, 0, 6, 4.6],
    paint: 'petal', mirror: rz !== 0, sway: [0, 4, 0.05] }));
  parts.push({ name: 'head_bloom', bone: 'Head', pivot: [1.3, -2.2, -1.2], box: [-0.9, -1.3, -0.9, 1.8, 1.3, 1.8], paint: 'blossom', mirror: true });
  parts.push({ name: 'head_leaf', bone: 'Head', pivot: [2, -1.4, -0.4], rotation: [10, 35, 30], box: [0, -4, 0, 0, 4, 2.6], paint: 'leaf', mirror: true, sway: [2, 6, 0.07] });
  [['BodyUpper', -1.8, 2, 1], ['BodyUpper', -1.8, 5.3, 0.9], ['BodyLower', -1.5, 3.5, 1], ['Tail1', -2, 3.8, 0.8], ['Tail2', -1.6, 4.6, 0.7]].forEach(([bone, y, z, k], i) =>
    parts.push({ name: 'spine_bloom' + i, bone, pivot: [0, y, z], box: [-k, -1.3 * k, -k, 2 * k, 1.3 * k, 2 * k], paint: 'blossom' }));
  parts.push({ name: 'tail_leaf', bone: 'Club', pivot: [1.6, 0.2, 2], rotation: [0, 24, 0], box: [0, 0, 0, 3.4, 0, 6], paint: 'leaf', mirror: true, sway: [1, 6, 0.06] });
  parts.push({ name: 'tail_petal', bone: 'Club', pivot: [0, 0.1, 6.5], box: [-1.6, 0, 0, 3.2, 0, 5], paint: 'petal', sway: [1, 5, 0.05] });
  out('blossom', 'fire', 'Blossom: a flower-petal collar behind the head, blossoms on the head and spine, leaf ears and a leafy tail tip.', parts,
    { tint: { petalBase: [240, 110, 175, 0.55], petalTip: [255, 228, 240, 0.7] } });
}

// ------------------------------------------------------------------------------------------------ Dune
out('dune', 'fire', 'Dune: a tall desert sail along the back (like a dimetrodon), a rhino horn, swept brow horns and ear frills.', [
  { name: 'sail_neck2', bone: 'Neck2', pivot: [0, -2.7, -5.1], box: [0, -3, 0, 0, 3, 7], paint: 'sail' },
  { name: 'sail_body1', bone: 'BodyUpper', pivot: [0, -1.8, 0], box: [0, -10, 0, 0, 10, 7], paint: 'sail' },
  { name: 'sail_body2', bone: 'BodyLower', pivot: [0, -1.5, 0], box: [0, -11.5, 0, 0, 11.5, 7], paint: 'sail' },
  { name: 'sail_tail1', bone: 'Tail1', pivot: [0, -2, 1], box: [0, -7.5, 0, 0, 7.5, 6], paint: 'sail' },
  { name: 'sail_tail2', bone: 'Tail2', pivot: [0, -1.6, 0.9], box: [0, -3.5, 0, 0, 3.5, 8], paint: 'sail' },
  { name: 'nose_horn', bone: 'HeadFront', pivot: [0, -1.5, -3.6], w: 1.3, taper: 0.7, paint: 'horn',
    segments: [{ len: 2.4, rot: [32, 0, 0] }, { len: 2, rot: [8, 0, 0] }] },
  { name: 'brow_horn', bone: 'Head', pivot: [1.4, -2.2, -1], w: 1.1, taper: 0.75, paint: 'horn', mirror: true,
    segments: [{ len: 3, rot: [-50, 0, 25] }, { len: 2.6, rot: [-80, 0, 14] }] },
  { name: 'ear_frill', bone: 'Head', pivot: [2, -1, -0.5], rotation: [0, 40, 15], box: [0, -3, 0, 0, 4, 4], paint: 'sail', mirror: true, sway: [1, 6, 0.08] },
], { tint: { sailBase: [200, 130, 60, 0.4], sailTip: [250, 225, 165, 0.75], sailBand: [90, 45, 15, 0.75] } });

// ------------------------------------------------------------------------------------------------ Cinder
{
  const parts = [
    { name: 'lava_horn', bone: 'Head', pivot: [1.4, -2.2, -1.2], w: 1.6, taper: 0.75, paint: 'rock', glow: true, mirror: true,
      segments: [{ len: 2.5, rot: [-30, 0, 30] }, { len: 2.5, rot: [-55, 0, 18] }, { len: 2, rot: [-80, 0, 5] }] },
    { name: 'crest_rock', bone: 'Head', pivot: [0, -2.2, -2], box: [-0.8, -1.6, -1, 1.6, 1.6, 2], paint: 'rock', glow: true },
    { name: 'chin_spike', bone: 'Jaw', pivot: [0.8, 0.6, -2], rotation: [30, 0, -15], box: [-0.4, 0, -0.4, 0.8, 2, 0.8], paint: 'rock', glow: true, mirror: true },
    { name: 'club_magma', bone: 'Club', pivot: [0, -0.4, 5], box: [-2.2, -1.2, -2, 4.4, 1.2, 4], paint: 'rock', glow: true },
  ];
  [['BodyUpper', -1.8, 1.6, 1.3], ['BodyUpper', -1.8, 5, 1.1], ['BodyLower', -1.5, 2, 1.4], ['BodyLower', -1.5, 5.5, 1.2], ['Tail1', -2, 3.6, 1], ['Tail2', -1.6, 4.2, 0.85], ['Tail3', -1.3, 4.5, 0.7]]
    .forEach(([bone, y, z, k], i) => parts.push({ name: 'vent' + i, bone, pivot: [0, y, z], rotation: [16, 0, 0], box: [-k, -2.2 * k, -k, 2 * k, 2.2 * k, 2 * k], paint: 'rock', glow: true }));
  out('cinder', 'fire', 'Cinder: glowing volcanic rock horns, magma vents down the spine, ember chin spikes and a magma tail club.', parts);
}

// ------------------------------------------------------------------------------------------------ Tempest
out('tempest', 'lightning', 'Tempest: a feathered storm plume with lightning-yellow shafts, cheek feathers, back feathers and a tail fan.', [
  { name: 'plume', bone: 'Head', pivot: [0, -2.2, -1.5], rotation: [-55, 0, 0], box: [0, -8, -1.6, 0, 8, 3.2], paint: 'feather', glow: true, sway: [0, 6, 0.06] },
  { name: 'plume_side', bone: 'Head', pivot: [0.8, -2.2, -1.2], rotation: [-50, 0, 22], box: [0, -6.5, -1.4, 0, 6.5, 2.8], paint: 'feather', glow: true, mirror: true, sway: [0, 6, 0.07] },
  { name: 'cheek', bone: 'Head', pivot: [2, -0.5, -1], rotation: [0, 45, 10], box: [0, -1.4, 0, 0, 2.8, 5], paint: 'feather', glow: true, mirror: true, sway: [1, 5, 0.08] },
  { name: 'back1', bone: 'BodyUpper', pivot: [0, -1.8, 2], rotation: [-60, 0, 0], box: [0, -4.5, -1.1, 0, 4.5, 2.2], paint: 'feather', glow: true },
  { name: 'back2', bone: 'BodyLower', pivot: [0, -1.5, 3], rotation: [-60, 0, 0], box: [0, -4.5, -1.1, 0, 4.5, 2.2], paint: 'feather', glow: true },
  { name: 'fan_mid', bone: 'Club', pivot: [0, 0.4, 6], box: [-1.5, 0, 0, 3, 0, 9], paint: 'feather', glow: true, sway: [1, 5, 0.06] },
  { name: 'fan_side', bone: 'Club', pivot: [0.8, 0.4, 5.5], rotation: [0, 30, 0], box: [-1.4, 0, 0, 2.8, 0, 8], paint: 'feather', glow: true, mirror: true, sway: [1, 5, 0.07] },
]);

// ------------------------------------------------------------------------------------------------ Eclipse
out('eclipse', 'lightning', 'Eclipse: crescent-moon horns, a moon gem on the brow and a shadowy star-flecked mane down the neck and tail.', [
  { name: 'crescent', bone: 'Head', pivot: [1.5, -2.2, -1.5], w: 1.1, taper: 0.8, paint: 'moon', glow: true, mirror: true,
    segments: [{ len: 2.2, rot: [-10, 0, 40] }, { len: 2.2, rot: [-30, 0, 10] }, { len: 2.2, rot: [-55, 0, -25] }, { len: 1.8, rot: [-75, 0, -55] }] },
  { name: 'moon_gem', bone: 'HeadFront', pivot: [0, -1.5, -1.5], box: [-0.7, -0.5, -0.7, 1.4, 0.5, 1.4], paint: 'moon', glow: true },
  { name: 'mane1', bone: 'Neck1', pivot: [0, -2, -2.5], rotation: [-50, 0, 0], box: [0, -4.5, -1.5, 0, 4.5, 3], paint: 'wisp', glow: true, sway: [0, 5, 0.05] },
  { name: 'mane2', bone: 'Neck2', pivot: [0, -2.7, -2.5], rotation: [-50, 0, 0], box: [0, -5, -1.6, 0, 5, 3.2], paint: 'wisp', glow: true, sway: [0, 5, 0.06] },
  { name: 'mane2_side', bone: 'Neck2', pivot: [0.8, -2.5, -2.5], rotation: [-45, 0, 30], box: [0, -4, -1.4, 0, 4, 2.8], paint: 'wisp', glow: true, mirror: true, sway: [0, 5, 0.07] },
  { name: 'mane3', bone: 'Neck3', pivot: [0, -1.6, -3.5], rotation: [-50, 0, 0], box: [0, -4, -1.4, 0, 4, 2.8], paint: 'wisp', glow: true, sway: [0, 5, 0.06] },
  { name: 'tail_wisp', bone: 'Club', pivot: [0, -0.4, 5], rotation: [-30, 0, 0], box: [0, -4, -1.5, 0, 4, 3], paint: 'wisp', glow: true, mirror: false, sway: [2, 8, 0.05] },
]);

// ------------------------------------------------------------------------------------------------ Matrix
{
  const parts = [
    { name: 'visor', bone: 'Head', pivot: [0, -0.9, -2.6], box: [-2.25, -0.45, -2.6, 4.5, 0.9, 3.2], paint: 'code', glow: true },
  ];
  // Glitch cubes orbiting the body and the head (each turns around its own pivot).
  [[0, -4.5, 3.5, 7, 2, 0, 3], [0, -6, 3.5, 8, 1.6, 120, 2.4], [0, -3.5, 3.5, 6.5, 1.4, 240, 3.6], [0, -7, 3.5, 5.5, 1.2, 60, -2.8]].forEach(([x, y, z, r, s, a, sp], i) =>
    parts.push({ name: 'orbit' + i, bone: 'BodyUpper', pivot: [x, y, z], rotation: [0, a, 0], box: [r, -s / 2, -s / 2, s, s, s], paint: 'code', glow: true, spin: [1, sp] }));
  [[3.5, 1.2, 0, -5], [4.2, 1, 180, -4]].forEach(([r, s, a, sp], i) =>
    parts.push({ name: 'halo' + i, bone: 'Head', pivot: [0, -4, -2.5], rotation: [0, a, 0], box: [r, -s / 2, -s / 2, s, s, s], paint: 'code', glow: true, spin: [1, sp] }));
  [['BodyUpper', -1.8, 2], ['BodyUpper', -1.8, 5], ['BodyLower', -1.5, 3.5], ['Tail1', -2, 3.5], ['Tail2', -1.6, 4.5]].forEach(([bone, y, z], i) =>
    parts.push({ name: 'data' + i, bone, pivot: [0, y, z], rotation: [22, 0, 0], box: [-0.3, -3.2 + i * 0.3, -0.3, 0.6, 3.2 - i * 0.3, 0.6], paint: 'code', glow: true }));
  out('matrix', 'lightning', 'Matrix: a glowing code visor, glitch cubes orbiting its body and head, and data spines.', parts);
}

// ------------------------------------------------------------------------------------------------ Starfall
out('starfall', 'lightning', 'Starfall: curved comet-crystal horns, a star crystal crown, star shards floating over the spine and a comet tail.', [
  { name: 'comet_horn', bone: 'Head', pivot: [1.3, -2.2, -1.5], w: 1.3, taper: 0.7, paint: 'crystal', glow: true, mirror: true,
    segments: [{ len: 3, rot: [-35, 0, 20] }, { len: 3, rot: [-60, 0, 12] }, { len: 2.5, rot: [-80, 0, 5] }] },
  { name: 'crown', bone: 'Head', pivot: [0, -2.2, -2.5], rotation: [-30, 0, 0], box: [-0.6, -3.5, -0.6, 1.2, 3.5, 1.2], paint: 'crystal', glow: true },
  { name: 'shard1', bone: 'BodyUpper', pivot: [0, -6, 3.5], rotation: [45, 0, 45], box: [-0.8, -0.8, -0.8, 1.6, 1.6, 1.6], paint: 'star', glow: true, spin: [1, 3] },
  { name: 'shard2', bone: 'BodyLower', pivot: [0, -5.5, 3.5], rotation: [45, 0, 45], box: [-0.7, -0.7, -0.7, 1.4, 1.4, 1.4], paint: 'star', glow: true, spin: [1, -4] },
  { name: 'shard3', bone: 'Tail1', pivot: [0, -5, 3.5], rotation: [45, 0, 45], box: [-0.5, -0.5, -0.5, 1, 1, 1], paint: 'star', glow: true, spin: [1, 5] },
  { name: 'comet_tail', bone: 'Club', pivot: [0, 0, 5], box: [-0.6, -0.6, 0, 1.2, 1.2, 6], paint: 'crystal', glow: true },
  { name: 'comet_tail_side', bone: 'Club', pivot: [0.6, 0, 5], rotation: [0, 25, 0], box: [-0.45, -0.45, 0, 0.9, 0.9, 4.5], paint: 'crystal', glow: true, mirror: true },
]);

// ------------------------------------------------------------------------------------------------ Black Frost
{
  const parts = [
    { name: 'ice_crown', bone: 'Head', pivot: [1.8, -2.2, -1], w: 1.2, taper: 0.7, paint: 'icicle', glow: true, mirror: true,
      segments: [{ len: 3, rot: [-25, 0, 22] }, { len: 2.5, rot: [-50, 0, 12] }] },
    { name: 'ice_crown_mid', bone: 'Head', pivot: [0, -2.2, -1.8], rotation: [-20, 0, 0], box: [-0.6, -4.5, -0.6, 1.2, 4.5, 1.2], paint: 'icicle', glow: true },
  ];
  // Icicles hanging under the jaw, neck and belly.
  const hang = (bone, y, list, len) => list.forEach(([x, z], i) => parts.push({ name: `icicle_${bone}_${i}`, bone, pivot: [x, y, z],
    box: [-0.35, 0, -0.35, 0.7, len * (1 - i * 0.08), 0.7], paint: 'icicle', glow: true, mirror: x !== 0 }));
  hang('Jaw', 0.6, [[1.4, -1.5], [1.2, -3.5], [0, -4.8]], 2.2);
  hang('Neck2', 2.3, [[1.2, -2], [0, -4]], 2.6);
  hang('BodyUpper', 5.2, [[2, 2], [0, 4.5], [1.5, 6]], 3);
  hang('BodyLower', 4.5, [[2.5, 2], [0, 4.5]], 2.6);
  // Exposed ribs standing proud of the flanks.
  [1.5, 3, 4.5, 6].forEach((z, i) => parts.push({ name: 'rib_upper' + i, bone: 'BodyUpper', pivot: [3.05, -1.4, z], rotation: [0, 0, -8],
    box: [0, 0, -0.35, 0.5, 5.6, 0.7], paint: 'bone', mirror: true }));
  [1.5, 3.5, 5.5].forEach((z, i) => parts.push({ name: 'rib_lower' + i, bone: 'BodyLower', pivot: [3.55, -1.2, z], rotation: [0, 0, -8],
    box: [0, 0, -0.35, 0.5, 5, 0.7], paint: 'bone', mirror: true }));
  [['BodyUpper', -1.8, 2], ['BodyUpper', -1.8, 5.5], ['BodyLower', -1.5, 3], ['Tail1', -2, 3.5]].forEach(([bone, y, z], i) =>
    parts.push({ name: 'spine_shard' + i, bone, pivot: [0, y, z], rotation: [25, 0, 0], box: [-0.5, -3 + i * 0.4, -0.5, 1, 3 - i * 0.4, 1], paint: 'icicle', glow: true }));
  out('black_frost', 'ice', 'Black Frost: a crown of ice, icicles hanging from the jaw, neck and belly, exposed ribs and ice shards down the spine.', parts);
}

// ------------------------------------------------------------------------------------------------ Twinfang (body only: its heads are drawn by TwinHeadsLayer)
{
  const parts = [];
  [['BodyUpper', -1.8, 1.5], ['BodyUpper', -1.8, 4.5], ['BodyLower', -1.5, 2], ['BodyLower', -1.5, 5], ['Tail1', -2, 3.5], ['Tail2', -1.6, 4.5]].forEach(([bone, y, z], i) => {
    const fire = i % 2 === 0;
    parts.push({ name: 'spine' + i, bone, pivot: [fire ? -0.7 : 0.7, y, z], rotation: [24, 0, fire ? -10 : 10],
      box: [-0.6, -3 + i * 0.25, -0.6, 1.2, 3 - i * 0.25, 1.2], paint: fire ? 'flame' : 'frostcrystal', glow: true });
  });
  parts.push({ name: 'blade_fire', bone: 'Club', pivot: [-0.8, 0.2, 5.5], rotation: [0, -22, 0], box: [-4, 0, 0, 4, 0, 7], paint: 'flame', glow: true, sway: [1, 5, 0.06] });
  parts.push({ name: 'blade_frost', bone: 'Club', pivot: [0.8, 0.2, 5.5], rotation: [0, 22, 0], box: [0, 0, 0, 4, 0, 7], paint: 'frostcrystal', glow: true, sway: [1, -5, 0.06] });
  out('twinfang', 'fire', 'Twinfang: alternating flame spikes and ice crystals down the spine, and a fire blade and an ice blade on the tail.', parts);
}
console.log('designs written');
