// In-game guide text (JEI info pages). Loaded by datagen.js.
module.exports = function addGuide(lang, ELEMENTS) {
  const FIND = {
    blossom: 'Blossom dragons live in roosts in Cherry Groves, Flower Forests and Meadows: moss covered in pink petals and flowers, with a treasure hoard and a sleeping dragon. Roosts only appear in newly explored land, at least 800 blocks from world spawn.',
    tide: 'Tide dragons roost on Beaches and Stony Shores: mud, clay and prismarine around a treasure hoard. Only in newly explored land, 800+ blocks from spawn.',
    dune: 'Dune dragons roost in Deserts and Badlands, sleeping half-buried in the sand. They ambush players who come close. Only in newly explored land, 800+ blocks from spawn.',
    cinder: 'Cinder dragons roost on the Nether floor in any Nether biome: blackstone, netherrack, magma and fire around a treasure hoard.',
    echo: 'Echo dragons sleep in sculk-lined lairs deep underground in the Deep Dark (y -50 to -12), guarded by sculk shriekers. They cannot see you if you sneak.',
    tempest: 'Tempest dragons roost on mountain peaks (Jagged, Frozen and Stony Peaks, Windswept Hills) and in the Aerie\'s Storm Reaches: snow, packed ice and calcite around a treasure hoard.',
    eclipse: 'Eclipse dragons roost in Dark Forests and Old Growth Spruce Taigas. They sleep by day, hunt at night, and are hurt by sunlight.',
    aurum: 'Aurum dragons are rare: they sleep in hidden underground lairs (y -40 to 30) full of gold piles and gold blocks, anywhere in the Overworld. Taking their gold wakes them.',
    matrix: 'Matrix dragons sleep under rare Anomalies anywhere in the Overworld: a disc of corrupted black-and-green ground, glowing data pillars and a glitched cube floating in the air. Projectiles slow to a crawl near them, and they blink away from attacks.',
    starfall: 'Starfall dragons live only in the Aerie, the sky dimension (craft a Sky Feather to get there). They roost in Starfall Meadows: calcite and amethyst nests glittering with glowstone. Sky Spire chests in the Aerie also hold Starfall eggs.',
    twinfang: 'Twinfang dragons have two heads: one breathes fire, the other frost. They roost where fire meets ice: in Biomes O\' Plenty Volcanic Plains and Volcanoes, and in Snowy Slopes and Ice Spikes. Their roosts are split down the middle, half netherrack and magma with gold, half snow and ice with silver.',
    black_frost: 'Black Frost does not spawn naturally. Craft a Dread Horn (dread shards, a dragonbone and a goat horn) and blow it at night: Black Frost arrives with the Dread Queen riding it.',
  };
  for (const e of ELEMENTS) {
    lang['jei.iafexpansion.find.' + e.id] = FIND[e.id];
    if (e.hatch) {
      lang['jei.iafexpansion.hatch.' + e.id] = 'Hatching: ' + e.hatchHint + '. It takes about 6 minutes, and the egg wobbles while the conditions are met. The baby is tamed to whoever placed the egg.';
    }
  }
  Object.assign(lang, {
    'jei.iafexpansion.egg_source': 'Getting eggs: kill an adult (stage 4 or 5) female %1$s, then right-click her body with an empty hand to harvest it: she drops her heart and an egg. Two tamed %1$s of opposite genders fed their breeding food also lay eggs.',
    'jei.iafexpansion.scale_source': 'Dropped by %1$s: right-click a dead one with an empty hand to harvest scales and meat.',
    'jei.iafexpansion.blood_source': 'Right-click a dead %1$s with a glass bottle to collect its blood.',
    'jei.iafexpansion.heart_source': 'Keep harvesting a dead %1$s with an empty hand: halfway through it drops its heart (adult females also drop an egg).',
    'jei.iafexpansion.forge_use': 'Elemental Dragonforge: put %1$s Blood and an iron ingot inside, then have a %1$s breathe on the forge. Crafted from deepslate bricks, dragonbones and the dragon\'s heart.',
    'jei.iafexpansion.forge_category': 'Elemental Dragonforge',
    'jei.iafexpansion.forge_breath': 'Needs a %s breathing on it',
    'jei.iafexpansion.aurum_tame': 'Aurum dragons never hatch from eggs. Find one asleep in its lair, sneak up to it (or hold a gold block, which also keeps it asleep), and right-click it with gold blocks: each has a 1 in 12 chance to tame it. If it wakes, back off and it will settle back to sleep in its lair.',
    'jei.iafexpansion.dread_horn': 'Blow it at night to summon Black Frost, a boss dragon ridden by the Dread Queen. Black Frost freezes its targets and whatever it kills rises as a Dread mob. Consumed on use.',
    'jei.iafexpansion.black_frost_drop': 'Dropped by Black Frost when its body is harvested.',
  });
};
