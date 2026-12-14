# Ice and Fire: Dragon Expansion

A Forge 1.20.1 addon for [Ice and Fire](https://www.curseforge.com/minecraft/mc-mods/ice-and-fire-dragons) that adds ten new dragons, each with its own breath, roosts, eggs, gear and elemental dragonforge.

| Dragon | Where to find it | How the egg hatches |
|---|---|---|
| **Blossom** | Roosts in Cherry Groves, Flower Forests, Meadows | With 4+ flowers within 3 blocks |
| **Tide** | Roosts on Beaches and Stony Shores | Underwater |
| **Dune** | Roosts in Deserts and Badlands (sleeps buried in sand) | On sand, open sky, by day |
| **Cinder** | Roosts on the Nether floor | In lava or on magma |
| **Echo** | Sculk lairs in the Deep Dark | On sculk, light 7 or lower |
| **Tempest** | Roosts on mountain peaks | At height 150+, open sky |
| **Eclipse** | Roosts in Dark Forests (active at night) | Light level 3 or lower |
| **Aurum** | Rare underground gold lairs | Never: tame a sleeping one with gold blocks |
| **Matrix** | Rare glitched Anomalies anywhere in the Overworld (bullet time, blinks away from attacks) | On a block of redstone |
| **Black Frost** | Summoned with a Dread Horn at night, ridden by the Dread Queen | Boss, cannot be tamed |

Roosts only generate in newly explored chunks, at least 800 blocks from world spawn. Eggs come from harvesting the body of an adult female (empty hand) or from breeding two tamed dragons of the same element.

Each element has dragonsteel tools and armor (crafted from dragonsteel made in its elemental dragonforge, which needs that dragon's breath), scale armor, blood, heart and meat. With JEI installed, every egg and drop has an info page explaining how to get it; with Jade installed, looking at any dragon shows its color, stage, gender and owner.

## Commands

- `/dragons` lists your tamed dragons (Ice and Fire and expansion) with clickable coordinates, loaded or not.
- `/dragons all` lists everyone's (operators, or the owner of a singleplayer/LAN world).
- `/dragons rescan` saves the world and rescans it for tamed dragons (same permission).

## Requirements

- Minecraft 1.20.1, Forge 47+
- Ice and Fire 2.1.13 (1.20.1) and Citadel 2.4.1+
- Optional: JEI, Jade

Install on the server **and** every client. Settings (spawn rates, breath damage, griefing, Black Frost stats) are in `config/iafexpansion-common.toml`.

## Building

The third-party mod jars are not included in this repository. Put these files in `libs/` (exact names):

- `iceandfire-2.1.13-1.20.1-beta-5.jar`
- `citadel-2.6.3-1.20.1.jar`
- `jei-1.20.1-forge-15.75.0.244.jar` (compile-only)
- `Jade-1.20.1-Forge-11.13.3.jar` (compile-only)

Then, with Java 17:

```
./gradlew build                # jar in build/libs/
./gradlew runGameTestServer    # in-game automated tests
./gradlew runClient            # dev client
```

`tools/datagen.js` (Node.js) regenerates the JSON resources and `tools/TexGen.java` regenerates the placeholder textures from Ice and Fire's (`java tools/TexGen.java <iceandfire assets dir> src/main/resources/assets/iafexpansion`).

## License

LGPL-3.0, like Ice and Fire. The placeholder textures are recolors of Ice and Fire's textures.
