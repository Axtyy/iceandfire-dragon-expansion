# Ice and Fire: Dragon Expansion

A Forge 1.20.1 addon for [Ice and Fire](https://www.curseforge.com/minecraft/mc-mods/ice-and-fire-dragons) that adds twelve new dragons, each with its own breath, roosts, eggs, gear and elemental dragonforge.

![All twelve dragons](docs/showcase/gallery.png)

| Dragon | Where to find it | How the egg hatches |
|---|---|---|
| **Blossom** | Roosts in Cherry Groves, Flower Forests, Meadows | With 4+ flowers within 3 blocks |
| **Tide** | Roosts on Beaches and Stony Shores | Underwater |
| **Dune** | Roosts in Deserts and Badlands (sleeps buried in sand) | On sand, open sky, by day |
| **Cinder** | Roosts on the Nether floor | In lava or on magma |
| **Echo** | Sculk lairs in the Deep Dark | On sculk, light 7 or lower |
| **Tempest** | Roosts on mountain peaks and in the Aerie's Storm Reaches | At height 150+, open sky |
| **Eclipse** | Roosts in Dark Forests (active at night) | Light level 3 or lower |
| **Aurum** | Rare underground gold lairs | Never: tame a sleeping one with gold blocks |
| **Matrix** | Rare glitched Anomalies anywhere in the Overworld (bullet time, blinks away from attacks) | On a block of redstone |
| **Starfall** | Roosts in Starfall Meadows in the Aerie; eggs also in Sky Spire chests | At night, height 120+, open sky |
| **Twinfang** | Two-headed (one fire head, one frost head). Split roosts in Volcanic Plains, Volcanoes (Biomes O' Plenty), Snowy Slopes and Ice Spikes | With both fire and ice within 2 blocks |
| **Black Frost** | Summoned with a Dread Horn at night, ridden by the Dread Queen | Boss, cannot be tamed |

Roosts only generate in newly explored chunks, at least 800 blocks from world spawn. Eggs come from harvesting the body of an adult female (empty hand) or from breeding two tamed dragons of the same element.

### Dens (1.7)

Roosts hold young, stage 3 dragons, which never drop eggs. The adults live in **dens**: the expansion's version of Ice and Fire's dragon caves. Every dragon that lays eggs (all but Aurum and Black Frost) has one. A den is a sealed cavern deep under its dragon's roost biomes. Its walls are the element's stone with ore veins, stalactites hang from the ceiling, and the floor holds treasure piles and one of Ice and Fire's dragon cave chests. A **stage 4 or 5 dragon** sleeps in the middle. Kill a female and harvest her body to get an egg.

| Dragon | Den |
|---|---|
| **Blossom** | Mossy caverns lit by spore blossoms, emerald ore |
| **Tide** | Prismarine under the shore, sea lanterns, sapphire and lapis, silver |
| **Dune** | Sandstone and terracotta, gold and emerald ore |
| **Cinder** | Basalt and blackstone sealed in the Nether's netherrack (y 28 to 80), nether gold, quartz, ancient debris |
| **Echo** | Dark deepslate and sculk in the Deep Dark (y -44 to -22), diamond and budding amethyst |
| **Tempest** | Calcite and packed ice inside peaks and Storm Reach islands, copper and budding amethyst |
| **Eclipse** | Pitch-dark deepslate and tuff with crying obsidian |
| **Matrix** | Black and green concrete, froglights, redstone ore (rare) |
| **Starfall** | Amethyst and calcite inside Starfall Meadow islands, glowstone |
| **Twinfang** | Split: basalt, magma and gold on the west, ice, snow and silver on the east |

Dens follow the same 800-block rule as roosts. Their rarity is set per dragon with `<dragon>DenChance` in the `worldgen.dens` section of the config.

Every dragon also wears its own signature parts on top of Ice and Fire's body, which follow its animations: Blossom's petal collar, Tide's fin crest, Dune's desert sail, Cinder's volcanic horns and magma vents, Echo's glowing sculk tendrils, Tempest's storm plume, Eclipse's crescent horns, Aurum's gold crown, Matrix's orbiting glitch cubes, Starfall's comet-crystal horns, Black Frost's icicles and ribs, and Twinfang's flame and ice spines (see docs/showcase/parts).

Every dragon has its own patterned skin (petal rosettes, wave bands, desert diamondback stripes, glowing lava cracks and sculk rings, lightning streaks, starfields, gold scales) with markings that glow in the dark. Black Frost is a true undead dragon: exposed ribs and spine, a bare skull, torn wings and glowing frost cracks.

Each element has dragonsteel tools and armor (crafted from dragonsteel made in its elemental dragonforge, which needs that dragon's breath), scale armor, blood, heart and meat. With JEI installed, every egg and drop has an info page explaining how to get it; with Jade installed, looking at any dragon shows its color, stage, gender and owner.

## The Dread Lands

A frozen dimension under eternal night: Biomes O' Plenty's Dead Forest, Tundra, Muskeg and Wasteland Steppe plus the Bone Fields, Dread Wastes and Black Ice Sea, haunted by Ice and Fire's Dread mobs and dotted with Ice and Fire's (previously unused) Dread Ruins.

- **Getting in:** craft a **Dread Sigil** (4 dread shards around an Eye of Ender), find a Mausoleum (`/locate structure iceandfire:mausoleum`), stand on its Dread stone floor and use the sigil. A Dread Portal opens.
- **Getting out:** you arrive at a small shrine with a return portal; it takes you back beside the portal you came through.
- **Rimehold:** the Dread Queen's citadel stands at the centre of the dimension (X 0, Z 0). Walk into its courtyard and the Queen and Black Frost rise to fight. After they fall, Rimehold stays quiet for an hour.

## The Aerie

The Seal Above: an endless sky of floating islands. Biomes O' Plenty's Snowblossom Grove, Auroral Garden, Highland, Mystic Grove, Lavender Field and Jade Cliffs drift beside Cherry Groves and the Aerie's own Starfall Meadows and Storm Reaches.

- **Getting in:** craft a **Sky Feather** (amphithere feathers, a phantom membrane and an Eye of Ender), fly above height 250 in the Overworld and use it. You rise to the nearest island, **together with the tamed dragon you are riding**.
- **Getting out:** use the feather again, or fall off an island. Either way you drop back into the Overworld sky with Slow Falling.
- **Starfall dragons** (dragon #11) roost in Starfall Meadows. Their breath makes targets glow and dazzles them, and their charges burst like meteors.
- **Sky Spires:** ruined quartz observatories holding Wingbound treasure, including Starfall eggs.
- **The Stormcrown:** the Storm Sovereign's nest floats at the centre (X 0, Z 0). Land on it and the Storm Sovereign, a 700-health Tempest boss, rises to fight. It drops Tempest scales, eggs, a heart and a Sky Feather, and returns after an hour.

## Commands

- `/dragons` lists your tamed dragons (Ice and Fire and expansion) with clickable coordinates, loaded or not.
- `/dragons all` lists everyone's (operators, or the owner of a singleplayer/LAN world).
- `/dragons rescan` saves the world and rescans it for tamed dragons (same permission).

## Requirements

- Minecraft 1.20.1, Forge 47+
- Ice and Fire 2.1.13 (1.20.1) and Citadel 2.4.1+
- Biomes O' Plenty 18+ (and TerraBlender, which it needs): the Dread Lands and the Aerie use its biomes
- Optional: JEI, Jade

Install on the server **and** every client. Settings (spawn rates, breath damage, griefing, Black Frost stats) are in `config/iafexpansion-common.toml`.

## Building

The third-party mod jars are not included in this repository. `node tools/fetch-libs.js` (Node.js 18+) downloads them from Modrinth and verifies them, or put these files in `libs/` yourself (exact names):

- `iceandfire-2.1.13-1.20.1-beta-5.jar`
- `citadel-2.6.3-1.20.1.jar`
- `jei-1.20.1-forge-15.75.0.244.jar` (compile-only)
- `Jade-1.20.1-Forge-11.13.3.jar` (compile-only)
- `BiomesOPlenty-1.20.1-18.0.0.592.jar` and `TerraBlender-forge-1.20.1-3.0.1.11.jar` (runtime, for dev runs and tests)

Then, with Java 17:

```
./gradlew build                # jar in build/libs/
./gradlew runGameTestServer    # in-game automated tests
./gradlew runClient            # dev client
```

`tools/dimgen.js` (Node.js) regenerates the Dread Lands and Aerie data from vanilla's worldgen files, `tools/datagen.js` regenerates the JSON resources and `tools/TexGen.java` regenerates the textures from Ice and Fire's (patterns are painted per body part using the model UV maps in `tools/dragon_uv/`, made by `tools/uvdump.js`) (`java tools/TexGen.java <iceandfire assets dir> src/main/resources/assets/iafexpansion`).

### Automatic builds

GitHub Actions (`.github/workflows/build.yml`) builds every push to `main` and every pull request and runs the in-game tests. The jar is attached to the run, under **Artifacts** on the repository's Actions tab.

To publish a release, set `mod_version` in `gradle.properties`, then push a tag with the same version (`v1.7.0` for `mod_version=1.7.0`). If the build and tests pass, a GitHub release is created with the jar.

## License

LGPL-3.0, like Ice and Fire. The placeholder textures are recolors of Ice and Fire's textures.
