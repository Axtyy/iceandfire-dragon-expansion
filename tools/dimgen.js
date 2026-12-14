// Generates the Dread Lands and Aerie dimension data from vanilla worldgen files.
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

// ============================================================================================== THE AERIE
// The Seal Above: floating islands in an endless sky (vanilla's floating-islands terrain), reached with a Sky Feather.
write('dimension_type/aerie.json', {
  ambient_light: 0.0,
  bed_works: true,
  coordinate_scale: 1.0,
  effects: `${MOD}:aerie`,
  has_ceiling: false,
  has_raids: false,
  has_skylight: true,
  height: 320,
  infiniburn: '#minecraft:infiniburn_overworld',
  logical_height: 320,
  min_y: 0,
  monster_spawn_block_light_limit: 0,
  monster_spawn_light_level: { type: 'minecraft:uniform', value: { min_inclusive: 0, max_inclusive: 7 } },
  natural: true,
  piglin_safe: false,
  respawn_anchor_works: false,
  ultrawarm: false,
});

const fi = read('worldgen/noise_settings/floating_islands.json');
// Thinner, more open archipelago than vanilla's: islands only between about y 70 and 200, and less of them.
const AERIE_THINNING = 0.22;
{
  const outer = fi.noise_router.final_density.argument.argument2.argument.argument.argument2; // mul(gradient low, ...)
  Object.assign(outer.argument1, { from_y: 56, to_y: 92 });
  const inner = outer.argument2.argument2.argument2; // mul(gradient high, add(23.4375, base noise))
  Object.assign(inner.argument1, { from_y: 150, to_y: 236 });
  inner.argument2.argument1 = 23.4375 - AERIE_THINNING;
}
const aerieTop = seq(
  cond(biomeIs('starfall_meadow'), seq(cond(noise(0.35), block('minecraft:calcite')), block('minecraft:grass_block'))),
  cond(biomeIs('storm_reach'), seq(cond(noise(0.1), block('minecraft:tuff')), cond(noise(-0.25, 0.1), block('minecraft:calcite')), block('minecraft:grass_block'))),
  cond(biomeIs('biomesoplenty:jade_cliffs'), seq(cond(noise(0.2), block('minecraft:stone')), block('minecraft:grass_block'))),
  block('minecraft:grass_block'),
);
const aerieUnder = seq(
  cond(biomeIs('storm_reach'), block('minecraft:tuff')),
  cond(biomeIs('starfall_meadow'), seq(cond(noise(0.35), block('minecraft:calcite')), block('minecraft:dirt'))),
  block('minecraft:dirt'),
);
fi.surface_rule = seq(cond(floor(false), aerieTop), cond(floor(true), aerieUnder));
write('worldgen/noise_settings/aerie.json', fi);

const AERIE_FILTER = /lake_lava|monster_room|spring_lava|fossil|ore_infested|underwater_magma|disk_/;
function aerieBiome(base, effects, opts) {
  const b = read(base);
  const features = b.features.map(step => step.filter(f => !AERIE_FILTER.test(f) && !(opts.drop || []).some(d => f.includes(d))));
  return {
    has_precipitation: opts.rain,
    temperature: opts.temperature,
    downfall: opts.rain ? 0.8 : 0.4,
    effects: Object.assign({
      water_color: 0x3F76E4,
      water_fog_color: 0x050533,
      mood_sound: { sound: 'minecraft:ambient.cave', tick_delay: 6000, block_search_extent: 8, offset: 2 },
    }, effects),
    spawners: b.spawners,
    spawn_costs: b.spawn_costs || {},
    carvers: {},
    features,
  };
}
write('worldgen/biome/starfall_meadow.json', aerieBiome('worldgen/biome/meadow.json', {
  sky_color: 0x8DA2FF, fog_color: 0xC9D3FF, grass_color: 0x7FB8A8, foliage_color: 0x6FA898,
  particle: { options: { type: 'minecraft:end_rod' }, probability: 0.0025 },
  music: { sound: 'minecraft:music.overworld.meadow', min_delay: 12000, max_delay: 24000, replace_current_music: false },
}, { temperature: 0.3, rain: false }));
write('worldgen/biome/storm_reach.json', aerieBiome('worldgen/biome/meadow.json', {
  sky_color: 0x7A8AA6, fog_color: 0xAAB6C6, grass_color: 0x7E9A7A, foliage_color: 0x6E8A6A,
  particle: { options: { type: 'minecraft:white_ash' }, probability: 0.004 },
  additions_sound: { sound: 'minecraft:weather.rain.above', tick_chance: 0.004 },
}, { temperature: 0.5, rain: true, drop: ['flower_meadow', 'trees_meadow'] }));

const aeriePoint = (biome, temperature, humidity) => ({
  biome,
  parameters: { temperature, humidity, continentalness: any, erosion: any, weirdness: any, depth: 0, offset: 0 },
});
const AERIE_BIOMES = [
  aeriePoint('biomesoplenty:snowblossom_grove', [-1.0, -0.5], [-1.0, 0.0]),
  aeriePoint('biomesoplenty:auroral_garden', [-1.0, -0.5], [0.0, 1.0]),
  aeriePoint('biomesoplenty:highland', [-0.5, 0.0], [-1.0, -0.2]),
  aeriePoint(`${MOD}:storm_reach`, [-0.5, 0.0], [-0.2, 0.3]),
  aeriePoint('biomesoplenty:mystic_grove', [-0.5, 0.0], [0.3, 1.0]),
  aeriePoint(`${MOD}:starfall_meadow`, [0.0, 0.45], [-1.0, 0.0]),
  aeriePoint('minecraft:cherry_grove', [0.0, 0.45], [0.0, 1.0]),
  aeriePoint('biomesoplenty:lavender_field', [0.45, 1.0], [-1.0, 0.1]),
  aeriePoint('biomesoplenty:jade_cliffs', [0.45, 1.0], [0.1, 1.0]),
];
write('dimension/aerie.json', {
  type: `${MOD}:aerie`,
  generator: {
    type: 'minecraft:noise',
    settings: `${MOD}:aerie`,
    biome_source: { type: 'minecraft:multi_noise', biomes: AERIE_BIOMES },
  },
});

// ---------------------------------------------------------------------------------------------- sky spires
write('worldgen/configured_feature/sky_spire.json', { type: `${MOD}:sky_spire`, config: {} });
write('worldgen/placed_feature/sky_spire.json', {
  feature: `${MOD}:sky_spire`,
  placement: [
    { type: 'minecraft:rarity_filter', chance: 12 },
    { type: 'minecraft:in_square' },
    { type: 'minecraft:heightmap', heightmap: 'WORLD_SURFACE_WG' },
    { type: 'minecraft:biome' },
  ],
});
// The feature itself refuses to build outside the Aerie, so Overworld copies of these biomes are unaffected.
write('forge/biome_modifier/sky_spire.json', {
  type: 'forge:add_features',
  biomes: AERIE_BIOMES.map(b => b.biome),
  features: `${MOD}:sky_spire`,
  step: 'surface_structures',
});

console.log(`wrote ${files} dimension files`);
