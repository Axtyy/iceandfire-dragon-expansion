// Generates the addon's JSON resources (lang, models, blockstates, loot, recipes, tags, damage types, worldgen).
// Usage: node tools/datagen.js   (run from the addon folder)
const fs = require('fs');
const path = require('path');

const MOD = 'iafexpansion';
const RES = path.join(__dirname, '..', 'src', 'main', 'resources');
const ASSETS = path.join(RES, 'assets', MOD);
const DATA = path.join(RES, 'data');

// Mirrors DragonElement.java
const ELEMENTS = [
  { id: 'blossom', name: 'Blossom', family: 'fire', hatch: true, colors: ['rose', 'coral', 'lilac', 'pearl'],
    hatchHint: 'Hatches surrounded by flowers', sword: 'Charms monsters, extra damage to the undead',
    steelArmor: 'Full set: Regeneration', scaleArmor: 'Full set: resists Blossom breath',
    biomes: ['minecraft:cherry_grove', 'minecraft:flower_forest', 'minecraft:meadow'] },
  { id: 'tide', name: 'Tide', family: 'ice', hatch: true, colors: ['abyssal', 'kelp', 'reef', 'brine'],
    hatchHint: 'Hatches underwater', sword: 'Soaks targets: slowed, and double damage from lightning',
    steelArmor: 'Full set: Water Breathing and Dolphin\'s Grace', scaleArmor: 'Full set: resists Tide breath',
    biomes: ['minecraft:beach', 'minecraft:stony_shore'] },
  { id: 'dune', name: 'Dune', family: 'fire', hatch: true, colors: ['ochre', 'umber', 'dunegold', 'rust'],
    hatchHint: 'Hatches on sand under the open sky by day', sword: 'Blinds and slows targets',
    steelArmor: 'Full set: Speed on sand', scaleArmor: 'Full set: resists Dune breath',
    biomes: ['minecraft:desert', 'minecraft:badlands', 'minecraft:wooded_badlands', 'minecraft:eroded_badlands'] },
  { id: 'cinder', name: 'Cinder', family: 'fire', hatch: true, colors: ['crimson', 'warped', 'basalt', 'obsidian'],
    hatchHint: 'Hatches in lava or on magma', sword: 'Sets targets ablaze',
    steelArmor: 'Full set: Fire Resistance', scaleArmor: 'Full set: resists Cinder breath',
    biomes: '#minecraft:is_nether' },
  { id: 'echo', name: 'Echo', family: 'lightning', hatch: true, colors: ['sculk', 'shrieker', 'hollow', 'ash'],
    hatchHint: 'Hatches on sculk, in the dark', sword: 'Engulfs targets in Darkness',
    steelArmor: 'Full set: immune to Darkness', scaleArmor: 'Full set: resists Echo breath',
    biomes: ['minecraft:deep_dark'] },
  { id: 'tempest', name: 'Tempest', family: 'lightning', hatch: true, colors: ['slate', 'dawn', 'dusk', 'cloud'],
    hatchHint: 'Hatches above height 150 under the open sky', sword: 'Hurls targets into the air',
    steelArmor: 'Full set: Jump Boost, glide while sneaking', scaleArmor: 'Full set: resists Tempest breath',
    biomes: ['minecraft:jagged_peaks', 'minecraft:frozen_peaks', 'minecraft:stony_peaks', 'minecraft:windswept_hills', 'iafexpansion:storm_reach'] },
  { id: 'eclipse', name: 'Eclipse', family: 'lightning', hatch: true, colors: ['umbra', 'moonlit', 'nightshade', 'starless'],
    hatchHint: 'Hatches in near-total darkness', sword: 'Darkness and Weakness',
    steelArmor: 'Full set: Night Vision, invisible when sneaking in the dark', scaleArmor: 'Full set: resists Eclipse breath',
    biomes: ['minecraft:dark_forest', 'minecraft:old_growth_spruce_taiga'] },
  { id: 'aurum', name: 'Aurum', family: 'fire', hatch: false, colors: ['gilded'],
    scaleArmor: 'Full set: Luck. Resists Aurum breath', biomes: '#minecraft:is_overworld' },
  { id: 'black_frost', name: 'Black Frost', family: 'ice', hatch: false, colors: [] },
  { id: 'matrix', name: 'Matrix', family: 'lightning', hatch: true, colors: ['code', 'amber', 'cyan', 'static'],
    hatchHint: 'Hatches on a block of redstone', sword: 'Glitches targets: they jitter and slow down',
    steelArmor: 'Full set: immune to Glitched', scaleArmor: 'Full set: resists Matrix breath',
    biomes: '#minecraft:is_overworld' },
  { id: 'starfall', name: 'Starfall', family: 'lightning', hatch: true, colors: ['nebula', 'comet', 'meteor', 'eventide'],
    hatchHint: 'Hatches at night, above height 120, under the open sky', sword: 'Marks targets with Glowing and dazzles them',
    steelArmor: 'Full set: Slow Falling while sneaking in the air, Night Vision', scaleArmor: 'Full set: resists Starfall breath',
    biomes: ['iafexpansion:starfall_meadow'] },
  { id: 'twinfang', name: 'Twinfang', family: 'fire', hatch: true, colors: ['solstice', 'equinox', 'ashrime', 'aurora'],
    hatchHint: 'Hatches with both fire (lava, magma, fire or a campfire) and ice (ice or snow) within 2 blocks', sword: 'Each hit either sets the target ablaze or freezes it solid',
    steelArmor: 'Full set: Fire Resistance, immune to freezing', scaleArmor: 'Full set: resists Twinfang breath',
    biomes: ['biomesoplenty:volcanic_plains', 'biomesoplenty:volcano', 'minecraft:snowy_slopes', 'minecraft:ice_spikes'] },
];
const FAMILY_SRC = { fire: 'red', ice: 'blue', lightning: 'electric' };
const FAMILY_FLESH = { fire: 'fire_dragon_flesh', ice: 'ice_dragon_flesh', lightning: 'lightning_dragon_flesh' };
const TOOLS = ['sword', 'pickaxe', 'axe', 'shovel', 'hoe'];
const ARMOR = ['helmet', 'chestplate', 'leggings', 'boots'];

let files = 0;
function write(file, obj) {
  fs.mkdirSync(path.dirname(file), { recursive: true });
  fs.writeFileSync(file, typeof obj === 'string' ? obj : JSON.stringify(obj, null, 2) + '\n');
  files++;
}
const title = s => s.split('_').map(w => w[0].toUpperCase() + w.slice(1)).join(' ');
const entityId = e => e.id === 'black_frost' ? 'black_frost' : `${e.id}_dragon`;
const hasSteel = e => e.hatch;
const hasScaleArmor = e => e.id !== 'black_frost';
const colorName = c => c === 'dunegold' ? 'Dune Gold' : title(c);

const lang = {
  'itemGroup.iafexpansion': 'Ice and Fire: Dragon Expansion',
  'entity.iafexpansion.element_egg': 'Dragon Egg',
  'entity.iafexpansion.element_charge': 'Dragon Charge',
  'entity.iafexpansion.gold_statue': 'Gold Statue',
  'entity.iafexpansion.dread_queen': 'Dread Queen',
  'effect.iafexpansion.soaked': 'Soaked',
  'effect.iafexpansion.charmed': 'Charmed',
  'effect.iafexpansion.glitched': 'Glitched',
  'item.iafexpansion.black_frost_heart': 'Heart of Black Frost',
  'item.iafexpansion.black_frost_scales': 'Black Frost Scales',
  'item.iafexpansion.gravebone': 'Gravebone',
  'item.iafexpansion.gravebone_blade': 'Gravebone Blade',
  'item.iafexpansion.gravebone_blade.desc': 'Freezes targets. Whatever it slays rises again as the Dread.',
  'item.iafexpansion.dread_horn': 'Dread Horn',
  'item.iafexpansion.dread_horn.desc': 'Blow it at night to call Black Frost and the Dread Queen.',
  'message.iafexpansion.aurum_awake': 'The Aurum dragon is awake. Back away until it settles back to sleep, then sneak up to it with a gold block.',
  'message.iafexpansion.aurum_gift': 'The Aurum dragon stirs and accepts your gift...',
  'message.iafexpansion.aurum_tamed': 'The Aurum dragon has accepted you as its keeper!',
  'message.iafexpansion.dread_horn_day': 'The horn is silent. Black Frost only answers at night.',
  'message.iafexpansion.black_frost_summoned': 'The sky freezes over. Black Frost and the Dread Queen answer the horn!',
  'gui.iafexpansion.forge_needs_breath': 'Needs dragon breath',
  'item.iafexpansion.dread_sigil': 'Dread Sigil',
  'item.iafexpansion.dread_sigil.desc': 'Use it on the floor inside a Mausoleum to open a portal to the Dread Lands.',
  'message.iafexpansion.dread_sigil_inside': 'You are already in the Dread Lands.',
  'message.iafexpansion.dread_sigil_need_mausoleum': 'The sigil only answers inside a Mausoleum.',
  'message.iafexpansion.dread_sigil_need_floor': 'Use the sigil on the Mausoleum floor, with three blocks of open space above.',
  'message.iafexpansion.dread_portal_opened': 'The Seal Below cracks. A Dread Portal opens.',
  'message.iafexpansion.dread_enter': 'You enter the Dread Lands. Rimehold, the Queen\'s citadel, lies at X %s, Z %s. Step into the portal to return.',
  'message.iafexpansion.rimehold_awakens': 'The Dread Queen rises from her throne, and Black Frost answers!',
  'message.iafexpansion.black_frost_defeated': 'Black Frost has fallen. Rimehold falls silent... for now.',
  'biome.iafexpansion.bone_fields': 'Bone Fields',
  'biome.iafexpansion.dread_wastes': 'Dread Wastes',
  'biome.iafexpansion.black_ice_sea': 'Black Ice Sea',
  'biome.iafexpansion.starfall_meadow': 'Starfall Meadow',
  'biome.iafexpansion.storm_reach': 'Storm Reach',
  'entity.iafexpansion.storm_sovereign': 'The Storm Sovereign',
  'item.iafexpansion.sky_feather': 'Sky Feather',
  'item.iafexpansion.sky_feather.desc': 'Use it above height 250 in the Overworld to rise into the Aerie, with the dragon you ride. Use it in the Aerie to return.',
  'message.iafexpansion.sky_feather_higher': 'The feather only lifts you from high in the sky. Fly above height %s first.',
  'message.iafexpansion.aerie_enter': 'You rise through the clouds into the Aerie. The Stormcrown, the Storm Sovereign\'s nest, floats at X %s, Z %s.',
  'message.iafexpansion.aerie_fell': 'You fell from the Aerie, and the wind carried you down to the world below.',
  'message.iafexpansion.storm_sovereign_awakens': 'Thunder rolls across the Stormcrown. The Storm Sovereign rises!',
  'message.iafexpansion.storm_sovereign_defeated': 'The Storm Sovereign has fallen. The skies grow quiet... for now.',
  'jei.iafexpansion.sky_feather': 'Craft it from amphithere feathers, a phantom membrane and an Eye of Ender. Fly above height 250 in the Overworld (on a dragon, or with an elytra) and use it: you rise into the Aerie, together with the dragon you are riding. The Aerie is a sky of floating islands: Biomes O\'Plenty groves, Storm Reaches where Tempest dragons roost, and Starfall Meadows, home of the Starfall dragon. Sky Spires hold old Wingbound treasure (Starfall eggs among it). The Stormcrown, nest of the Storm Sovereign, floats at X 0, Z 0. Use the feather again to return; falling off the islands also brings you home.',
  'jei.iafexpansion.dread_sigil': 'Craft it from dread shards (dropped by Dread mobs) and an Eye of Ender. Find a Mausoleum (/locate structure iceandfire:mausoleum), stand on its Dread stone floor and use the sigil: a Dread Portal opens. In the Dread Lands, Ice and Fire\'s Dread mobs roam frozen wastes and old ruins, and Rimehold, the Dread Queen\'s citadel, stands at the centre (X 0, Z 0). Walk into its courtyard to face the Queen and Black Frost. Step back into a portal to return.',
};

const item = (id, model) => write(path.join(ASSETS, 'models', 'item', `${id}.json`), model);
const generated = (id, tex = id) => item(id, { parent: 'minecraft:item/generated', textures: { layer0: `${MOD}:item/${tex}` } });
const shaped = (id, pattern, key, count = 1) => write(path.join(DATA, MOD, 'recipes', `${id}.json`),
  { type: 'minecraft:crafting_shaped', pattern, key, result: { item: `${MOD}:${id}`, count } });
const lootPool = (entries, rolls = 1) => ({ rolls, entries });
const customized = (name, weight) => ({ type: 'minecraft:item', name, weight,
  functions: [{ function: 'minecraft:set_count', count: { min: 1, max: 1 } }, { function: 'iceandfire:customize_to_dragon' }] });

const pickaxeBlocks = [], diamondBlocks = [];

for (const e of ELEMENTS) {
  const eid = entityId(e);
  lang[`entity.${MOD}.${eid}`] = e.id === 'black_frost' ? 'Black Frost' : `${e.name} Dragon`;
  lang[`item.${MOD}.${e.id}_dragon_spawn_egg`] = `${e.id === 'black_frost' ? 'Black Frost' : e.name + ' Dragon'} Spawn Egg`;
  item(`${e.id}_dragon_spawn_egg`, { parent: 'minecraft:item/template_spawn_egg' });
  lang[`death.attack.${MOD}.${e.id}_breath`] = `%1$s was engulfed by ${e.id === 'black_frost' ? 'Black Frost' : 'a ' + e.name + ' dragon'}'s breath`;
  lang[`death.attack.${MOD}.${e.id}_breath.player`] = `%1$s was engulfed by %2$s's ${e.name.toLowerCase()} breath`;
  write(path.join(DATA, MOD, 'damage_type', `${e.id}_breath.json`), { message_id: `${MOD}.${e.id}_breath`, scaling: 'when_caused_by_living_non_player', exhaustion: 0.1 });

  if (e.id === 'black_frost') {
    for (const g of ['male', 'female', 'skeleton']) {
      write(path.join(DATA, MOD, 'loot_tables', 'entities', 'dragon', `black_frost_${g}.json`), { type: 'minecraft:entity', pools: [
        lootPool([{ type: 'minecraft:item', name: `${MOD}:black_frost_scales`, functions: [{ function: 'minecraft:set_count', count: { min: 2, max: 5 } }] }]),
        lootPool([{ type: 'minecraft:item', name: `${MOD}:gravebone`, functions: [{ function: 'minecraft:set_count', count: { min: 1, max: 3 } }] }]),
      ] });
    }
    continue;
  }

  // per-color items
  for (const c of e.colors) {
    lang[`dragon.${MOD}.${c}`] = colorName(c);
    lang[`item.${MOD}.${c}_dragon_scales`] = `${colorName(c)} Dragon Scales`;
    generated(`${c}_dragon_scales`);
    if (e.hatch) {
      lang[`item.${MOD}.${c}_dragon_egg`] = `${colorName(c)} Dragon Egg`;
      generated(`${c}_dragon_egg`);
    }
  }
  if (e.hatch) {
    lang[`item.${MOD}.dragon_egg.hatch.${e.id}`] = e.hatchHint;
  }
  for (const part of ['blood', 'heart', 'flesh']) {
    lang[`item.${MOD}.${e.id}_dragon_${part}`] = `${e.name} Dragon ${title(part)}`;
    generated(`${e.id}_dragon_${part}`);
  }
  write(path.join(DATA, MOD, 'tags', 'items', `${e.id}_dragon_scales.json`), { values: e.colors.map(c => `${MOD}:${c}_dragon_scales`) });

  // loot tables in Ice and Fire's format: customize_to_dragon swaps the placeholder items for this dragon's own.
  const src = FAMILY_SRC[e.family];
  const scaleItem = `iceandfire:dragonscales_${src}`;
  const fleshItem = `iceandfire:${FAMILY_FLESH[e.family]}`;
  const lootDir = path.join(DATA, MOD, 'loot_tables', 'entities', 'dragon');
  write(path.join(lootDir, `${eid}_male.json`), { type: 'minecraft:entity', pools: [lootPool([customized(scaleItem, 60), customized(fleshItem, 40)])] });
  write(path.join(lootDir, `${eid}_female.json`), { type: 'minecraft:entity', pools: [lootPool([customized(scaleItem, 60), customized(fleshItem, 40)]
    .concat(e.hatch ? [customized(`iceandfire:dragonegg_${src}`, 2)] : []))] });
  write(path.join(lootDir, `${eid}_skeleton.json`), { type: 'minecraft:entity', pools: [lootPool([customized('iceandfire:dragonbone', 1)])] });

  // scale armor
  if (hasScaleArmor(e)) {
    const patterns = { helmet: ['SSS', 'S S'], chestplate: ['S S', 'SSS', 'SSS'], leggings: ['SSS', 'S S', 'S S'], boots: ['S S', 'S S'] };
    for (const a of ARMOR) {
      const id = `${e.id}_scale_${a}`;
      lang[`item.${MOD}.${id}`] = `${e.name} Dragon Scale ${title(a)}`;
      generated(id);
      shaped(id, patterns[a], { S: { tag: `${MOD}:${e.id}_dragon_scales` } });
    }
    lang[`item.${MOD}.scale_armor.desc.${e.id}`] = e.scaleArmor;
  }

  // dragonsteel, tools, armor and the forge
  if (hasSteel(e)) {
    const ingot = `${MOD}:${e.id}_dragonsteel_ingot`;
    lang[`item.${MOD}.${e.id}_dragonsteel_ingot`] = `${e.name} Dragonsteel Ingot`;
    generated(`${e.id}_dragonsteel_ingot`);
    const toolPatterns = { sword: [' I ', ' I ', ' S '], pickaxe: ['III', ' S ', ' S '], axe: ['II ', 'IS ', ' S '], shovel: [' I ', ' S ', ' S '], hoe: ['II ', ' S ', ' S '] };
    for (const t of TOOLS) {
      const id = `${e.id}_dragonsteel_${t}`;
      lang[`item.${MOD}.${id}`] = `${e.name} Dragonsteel ${title(t)}`;
      item(id, { parent: `iceandfire:item/dragonsteel_${e.family}_${t}`, textures: { layer0: `${MOD}:item/${id}` } });
      shaped(id, toolPatterns[t], { I: { item: ingot }, S: { item: 'minecraft:stick' } });
    }
    lang[`item.${MOD}.dragonsteel_sword.desc.${e.id}`] = e.sword;
    const armorPatterns = { helmet: ['III', 'I I'], chestplate: ['I I', 'III', 'III'], leggings: ['III', 'I I', 'I I'], boots: ['I I', 'I I'] };
    for (const a of ARMOR) {
      const id = `${e.id}_dragonsteel_${a}`;
      lang[`item.${MOD}.${id}`] = `${e.name} Dragonsteel ${title(a)}`;
      generated(id);
      shaped(id, armorPatterns[a], { I: { item: ingot } });
    }
    lang[`item.${MOD}.dragonsteel_armor.desc.${e.id}`] = e.steelArmor;

    const forge = `${e.id}_dragonforge`;
    lang[`block.${MOD}.${forge}`] = `${e.name} Dragonforge`;
    write(path.join(ASSETS, 'models', 'block', `${forge}.json`), { parent: 'minecraft:block/orientable',
      textures: { top: `${MOD}:block/${e.id}_dragonforge_brick`, side: `${MOD}:block/${e.id}_dragonforge_brick`, front: `${MOD}:block/${e.id}_dragonforge_core_disabled` } });
    write(path.join(ASSETS, 'models', 'block', `${forge}_lit.json`), { parent: 'minecraft:block/orientable',
      textures: { top: `${MOD}:block/${e.id}_dragonforge_brick`, side: `${MOD}:block/${e.id}_dragonforge_brick`, front: `${MOD}:block/${e.id}_dragonforge_core` } });
    const variants = {};
    for (const [facing, rot] of [['north', 0], ['east', 90], ['south', 180], ['west', 270]]) {
      for (const lit of [false, true]) {
        variants[`facing=${facing},lit=${lit}`] = Object.assign({ model: `${MOD}:block/${forge}${lit ? '_lit' : ''}` }, rot ? { y: rot } : {});
      }
    }
    write(path.join(ASSETS, 'blockstates', `${forge}.json`), { variants });
    item(forge, { parent: `${MOD}:block/${forge}` });
    write(path.join(DATA, MOD, 'loot_tables', 'blocks', `${forge}.json`), { type: 'minecraft:block', pools: [{ rolls: 1, entries: [{ type: 'minecraft:item', name: `${MOD}:${forge}` }], conditions: [{ condition: 'minecraft:survives_explosion' }] }] });
    shaped(forge, ['BDB', 'DHD', 'BDB'], { B: { item: 'minecraft:deepslate_bricks' }, D: { item: 'iceandfire:dragonbone' }, H: { item: `${MOD}:${e.id}_dragon_heart` } });
    pickaxeBlocks.push(`${MOD}:${forge}`);
    diamondBlocks.push(`${MOD}:${forge}`);
  }

  // world generation
  const underground = e.id === 'echo' || e.id === 'aurum';
  const nether = e.id === 'cinder';
  write(path.join(DATA, MOD, 'worldgen', 'configured_feature', `${e.id}_roost.json`), { type: `${MOD}:${e.id}_roost`, config: {} });
  const placement = [];
  if (underground) {
    const [min, max] = e.id === 'echo' ? [-50, -12] : [-40, 30];
    placement.push({ type: 'minecraft:in_square' });
    placement.push({ type: 'minecraft:height_range', height: { type: 'minecraft:uniform', min_inclusive: { absolute: min }, max_inclusive: { absolute: max } } });
  } else if (nether) {
    placement.push({ type: 'minecraft:in_square' });
    placement.push({ type: 'minecraft:height_range', height: { type: 'minecraft:uniform', min_inclusive: { absolute: 40 }, max_inclusive: { absolute: 90 } } });
  } else {
    placement.push({ type: 'minecraft:heightmap', heightmap: 'WORLD_SURFACE_WG' });
  }
  placement.push({ type: 'minecraft:biome' });
  write(path.join(DATA, MOD, 'worldgen', 'placed_feature', `${e.id}_roost.json`), { feature: `${MOD}:${e.id}_roost`, placement });
  write(path.join(DATA, MOD, 'forge', 'biome_modifier', `${e.id}_roost.json`), { type: 'forge:add_features', biomes: e.biomes,
    features: `${MOD}:${e.id}_roost`, step: underground ? 'underground_structures' : 'surface_structures' });

  // dens: sealed caves holding an adult (stage 4-5) dragon, whose harvested female body drops an egg (ElementDenFeature)
  if (e.hatch) {
    write(path.join(DATA, MOD, 'worldgen', 'configured_feature', `${e.id}_den.json`), { type: `${MOD}:${e.id}_den`, config: {} });
    const denPlacement = [];
    if (e.id === 'echo' || nether) {
      // the den's own center height: inside the Deep Dark, or inside the Nether's netherrack
      const [min, max] = e.id === 'echo' ? [-44, -22] : [28, 80];
      denPlacement.push({ type: 'minecraft:in_square' });
      denPlacement.push({ type: 'minecraft:height_range', height: { type: 'minecraft:uniform', min_inclusive: { absolute: min }, max_inclusive: { absolute: max } } });
    } else {
      // checked against the surface biome; the den itself digs in well below the ground
      denPlacement.push({ type: 'minecraft:heightmap', heightmap: 'WORLD_SURFACE_WG' });
    }
    denPlacement.push({ type: 'minecraft:biome' });
    write(path.join(DATA, MOD, 'worldgen', 'placed_feature', `${e.id}_den.json`), { feature: `${MOD}:${e.id}_den`, placement: denPlacement });
    write(path.join(DATA, MOD, 'forge', 'biome_modifier', `${e.id}_den.json`), { type: 'forge:add_features', biomes: e.biomes,
      features: `${MOD}:${e.id}_den`, step: 'underground_structures' });
  }
}

require('./guide_text')(lang, ELEMENTS);

// Black Frost and Dread items
generated('black_frost_heart');
generated('black_frost_scales');
generated('gravebone');
item('gravebone_blade', { parent: 'iceandfire:item/dread_sword', textures: { layer0: `${MOD}:item/gravebone_blade` } });
generated('dread_sigil');
generated('sky_feather');
shaped('sky_feather', [' F ', 'FPF', ' E '], { F: { item: 'iceandfire:amphithere_feather' }, P: { item: 'minecraft:phantom_membrane' }, E: { item: 'minecraft:ender_eye' } });

// Aerie loot: Sky Spire chests and the Storm Sovereign's body
const count = (min, max) => [{ function: 'minecraft:set_count', count: { min, max } }];
const entry = (name, weight, min = 1, max = 1) => Object.assign({ type: 'minecraft:item', name, weight }, max > 1 ? { functions: count(min, max) } : {});
const starfallEggs = ELEMENTS.find(e => e.id === 'starfall').colors.map(c => entry(`${MOD}:${c}_dragon_egg`, 1));
write(path.join(DATA, MOD, 'loot_tables', 'chests', 'sky_spire.json'), { type: 'minecraft:chest', pools: [
  { rolls: { min: 4, max: 7 }, entries: [
    entry('minecraft:amethyst_shard', 20, 2, 6), entry('minecraft:glowstone_dust', 18, 3, 9), entry('minecraft:phantom_membrane', 14, 1, 3),
    entry('iceandfire:amphithere_feather', 14, 2, 5), entry('minecraft:gold_ingot', 12, 2, 6), entry('minecraft:ender_pearl', 8, 1, 3),
    entry('minecraft:diamond', 5, 1, 2), entry('minecraft:emerald', 8, 1, 4), entry('iceandfire:lightning_dragon_blood', 3),
    entry('minecraft:golden_apple', 3), entry('minecraft:music_disc_otherside', 1),
  ] },
  { rolls: 1, entries: starfallEggs.concat([entry(`${MOD}:sky_feather`, 3), { type: 'minecraft:empty', weight: 13 }]) },
] });
write(path.join(DATA, MOD, 'loot_tables', 'entities', 'dragon', 'storm_sovereign.json'), { type: 'minecraft:entity', pools: [
  { rolls: { min: 3, max: 5 }, entries: ['slate', 'dawn', 'dusk', 'cloud'].map(c => entry(`${MOD}:${c}_dragon_scales`, 1, 3, 7)) },
  { rolls: 1, entries: [entry(`${MOD}:tempest_dragon_heart`, 1)] },
  { rolls: 1, entries: [entry(`${MOD}:sky_feather`, 1)] },
  { rolls: 1, entries: ['slate', 'dawn', 'dusk', 'cloud'].map(c => entry(`${MOD}:${c}_dragon_egg`, 1)) },
  { rolls: { min: 2, max: 4 }, entries: [entry('iceandfire:dragonbone', 1, 2, 5), entry(`${MOD}:tempest_dragon_flesh`, 1, 2, 5)] },
] });
item('dread_horn', { parent: 'minecraft:item/generated', textures: { layer0: `${MOD}:item/dread_horn` } });
shaped('gravebone_blade', [' G ', ' G ', ' S '], { G: { item: `${MOD}:gravebone` }, S: { item: 'minecraft:stick' } });
shaped('dread_horn', ['S S', 'SDS', ' G '], { S: { item: 'iceandfire:dread_shard' }, D: { item: 'iceandfire:dragonbone' }, G: { item: 'minecraft:goat_horn' } });

// tags
const tag = (file, values) => write(path.join(DATA, file), { replace: false, values });
tag('minecraft/tags/blocks/mineable/pickaxe.json', pickaxeBlocks);
tag('minecraft/tags/blocks/needs_diamond_tool.json', diamondBlocks);
tag('minecraft/tags/damage_type/bypasses_armor.json', [`${MOD}:echo_breath`]);
tag('minecraft/tags/damage_type/is_fire.json', [`${MOD}:cinder_breath`]);
tag('minecraft/tags/damage_type/is_freezing.json', [`${MOD}:black_frost_breath`]);
tag('minecraft/tags/damage_type/no_knockback.json', ELEMENTS.map(e => `${MOD}:${e.id}_breath`));

write(path.join(ASSETS, 'lang', 'en_us.json'), Object.fromEntries(Object.entries(lang).sort()));
console.log(`wrote ${files} files, ${Object.keys(lang).length} lang keys`);
