// Generates the Dread Lands dimension data from vanilla worldgen files.
// Usage: node tools/dimgen.js <vanilla data/minecraft dir>
// (Extract data/minecraft/... from Minecraft's client jar; nothing from it is committed except the modified outputs.)
const fs = require('fs');
const path = require('path');

const MOD = 'iafexpansion';
const VANILLA = process.argv[2];
const DATA = path.join(__dirname, '..', 'src', 'main', 'resources', 'data', MOD);
let files = 0;
function write(rel, obj) {
  const f = path.join(DATA, rel);
  fs.mkdirSync(path.dirname(f), { recursive: true });
  fs.writeFileSync(f, JSON.stringify(obj, null, 2) + '\n');
  files++;
}
const read = rel => JSON.parse(fs.readFileSync(path.join(VANILLA, rel), 'utf8'));
const block = name => ({ type: 'minecraft:block', result_state: { Name: name } });
const cond = (if_true, then_run) => ({ type: 'minecraft:condition', if_true, then_run });
const seq = (...sequence) => ({ type: 'minecraft:sequence', sequence });
const biomeIs = (...ids) => ({ type: 'minecraft:biome', biome_is: ids.map(i => i.includes(':') ? i : `${MOD}:${i}`) });
const noise = (min, max = 1.7976931348623157e308) => ({ type: 'minecraft:noise_threshold', noise: 'minecraft:surface', min_threshold: min, max_threshold: max });
const floor = (addSurfaceDepth = false) => ({ type: 'minecraft:stone_depth', offset: 0, surface_type: 'floor', add_surface_depth: addSurfaceDepth, secondary_depth_range: 0 });
const water = { type: 'minecraft:water', offset: -1, surface_depth_multiplier: 0, add_stone_depth: false };

// ---------------------------------------------------------------------------------------------- dimension type
write('dimension_type/dread_lands.json', {
  ambient_light: 0.05,
  bed_works: true,
  coordinate_scale: 1.0,
  effects: `${MOD}:dread_lands`,
  fixed_time: 18000,
  has_ceiling: false,
  has_raids: false,
  has_skylight: true,
  height: 384,
  infiniburn: '#minecraft:infiniburn_overworld',
  logical_height: 384,
  min_y: -64,
  monster_spawn_block_light_limit: 0,
  monster_spawn_light_level: { type: 'minecraft:uniform', value: { min_inclusive: 0, max_inclusive: 11 } },
  natural: false,
  piglin_safe: false,
  respawn_anchor_works: false,
  ultrawarm: false,
});

// ---------------------------------------------------------------------------------------------- noise settings
const ns = read('worldgen/noise_settings/overworld.json');
const [bedrockRule, , deepslateRule] = ns.surface_rule.sequence;
const topLayer = seq(
  cond(biomeIs('bone_fields'), seq(cond(noise(0.15), block('minecraft:bone_block')), cond(noise(-0.2, 0.15), block('minecraft:snow_block')), block('minecraft:coarse_dirt'))),
  cond(biomeIs('dread_wastes'), seq(cond(noise(0.25), block('minecraft:snow_block')), block('minecraft:soul_soil'))),
  cond(biomeIs('black_ice_sea'), block('minecraft:packed_ice')),
  cond(water, block('minecraft:snow_block')),
  block('minecraft:gravel'),
);
const underLayer = seq(
  cond(biomeIs('bone_fields'), block('minecraft:packed_ice')),
  cond(biomeIs('dread_wastes'), block('minecraft:soul_soil')),
  cond(biomeIs('black_ice_sea'), block('minecraft:packed_ice')),
  block('minecraft:coarse_dirt'),
);
ns.surface_rule = seq(
  bedrockRule,
  cond({ type: 'minecraft:above_preliminary_surface' }, seq(cond(floor(false), topLayer), cond(floor(true), underLayer))),
  deepslateRule,
);
write('worldgen/noise_settings/dread_lands.json', ns);

// ---------------------------------------------------------------------------------------------- biomes
const DREAD_EFFECTS = {
  sky_color: 0x2A2E33,
  fog_color: 0x6B7078,
  water_color: 0x2E3D4A,
  water_fog_color: 0x0F1A22,
  grass_color: 0x6E7A6B,
  foliage_color: 0x5E665B,
  particle: { options: { type: 'minecraft:white_ash' }, probability: 0.012 },
  ambient_sound: 'minecraft:ambient.soul_sand_valley.loop',
  mood_sound: { sound: 'minecraft:ambient.soul_sand_valley.mood', tick_delay: 6000, block_search_extent: 8, offset: 2 },
  additions_sound: { sound: 'minecraft:ambient.soul_sand_valley.additions', tick_chance: 0.0111 },
  music: { sound: 'minecraft:music.nether.soul_sand_valley', min_delay: 12000, max_delay: 24000, replace_current_music: false },
};
const noSpawns = { ambient: [], axolotls: [], creature: [], misc: [], monster: [], underground_water_creature: [], water_ambient: [], water_creature: [] };

function dreadBiome(base, extraSurface, temperature) {
  const b = read(base);
  const features = b.features.map(step => step.filter(f => !/village|pumpkin|sugar_cane|flower|trees_|patch_grass|berry/.test(f)));
  features[4] = features[4].concat(extraSurface);
  return {
    has_precipitation: true,
    temperature,
    downfall: 0.4,
    temperature_modifier: 'frozen',
    effects: DREAD_EFFECTS,
    spawners: noSpawns,
    spawn_costs: {},
    carvers: b.carvers,
    features,
  };
}
write('worldgen/biome/bone_fields.json', dreadBiome('worldgen/biome/snowy_plains.json', [`${MOD}:dread_ruin`], -0.7));
write('worldgen/biome/dread_wastes.json', dreadBiome('worldgen/biome/snowy_plains.json', [`${MOD}:dread_ruin`], -0.5));
write('worldgen/biome/black_ice_sea.json', dreadBiome('worldgen/biome/frozen_ocean.json', [], -0.8));

// ---------------------------------------------------------------------------------------------- dimension
const any = [-1.0, 1.0];
const land = [-0.19, 1.0];
const point = (biome, p) => ({
  biome,
  parameters: Object.assign({ temperature: any, humidity: any, continentalness: land, erosion: any, weirdness: any, depth: 0, offset: 0 }, p),
});
write('dimension/dread_lands.json', {
  type: `${MOD}:dread_lands`,
  generator: {
    type: 'minecraft:noise',
    settings: `${MOD}:dread_lands`,
    biome_source: {
      type: 'minecraft:multi_noise',
      biomes: [
        point(`${MOD}:black_ice_sea`, { continentalness: [-1.2, -0.19] }),
        point(`${MOD}:bone_fields`, { temperature: [-1.0, -0.45], humidity: [-1.0, 0.0] }),
        point('biomesoplenty:tundra', { temperature: [-1.0, -0.45], humidity: [0.0, 1.0] }),
        point(`${MOD}:dread_wastes`, { temperature: [-0.45, 0.2], humidity: [-1.0, -0.1] }),
        point('biomesoplenty:dead_forest', { temperature: [-0.45, 0.2], humidity: [-0.1, 1.0] }),
        point('biomesoplenty:muskeg', { temperature: [0.2, 1.0], humidity: [0.1, 1.0] }),
        point('biomesoplenty:wasteland_steppe', { temperature: [0.2, 1.0], humidity: [-1.0, 0.1] }),
      ],
    },
  },
});

// ---------------------------------------------------------------------------------------------- dread ruins
write('worldgen/configured_feature/dread_ruin.json', { type: `${MOD}:dread_ruin`, config: {} });
write('worldgen/placed_feature/dread_ruin.json', {
  feature: `${MOD}:dread_ruin`,
  placement: [
    { type: 'minecraft:rarity_filter', chance: 18 },
    { type: 'minecraft:in_square' },
    { type: 'minecraft:heightmap', heightmap: 'WORLD_SURFACE_WG' },
    { type: 'minecraft:biome' },
  ],
});

// ---------------------------------------------------------------------------------------------- dread sigil recipe
write('recipes/dread_sigil.json', {
  type: 'minecraft:crafting_shaped',
  pattern: [' S ', 'SES', ' S '],
  key: { S: { item: 'iceandfire:dread_shard' }, E: { item: 'minecraft:ender_eye' } },
  result: { item: `${MOD}:dread_sigil`, count: 1 },
});

console.log(`wrote ${files} dimension files`);
