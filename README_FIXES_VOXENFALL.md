# VOXENFALL — movement, assets, rendering, and animal fixes

This update keeps the existing libGDX/LWJGL project structure and Gradle configuration. The source remains Java 8 compatible.

## Changes

### Player movement

- Restored full WASD movement and applied velocity through separate X, Y, and Z collision passes.
- Restored normal downward gravity and stable ground-contact detection.
- SPACE now performs a clean jump; keeping SPACE held automatically jumps again only after the player lands.
- Plants use non-solid block definitions and no longer trigger swimming logic.
- Water movement uses damped buoyancy, gentle sinking, and smooth upward swimming instead of rapid surface oscillation.

### Asset names and block textures

- Renamed all 34 `.gltf` files to lowercase English `snake_case` names.
- Translated Italian node and texture names inside the supplied glTF JSON files to English.
- Removed all code and generation references to `SUGAR_CANE` and `MUSHROOM`.
- Terrain generation now uses only supplied terrain/plant assets, including `seagrass.gltf` and `kelp_cluster.gltf`.
- Rebuilt the atlas mapping for grass, dirt, stone, wood, leaves, wool, liquids, both underwater plants, glass, work blocks, and all eight ore textures.
- The clustered kelp texture is split using its original two UV halves.

### First-person block and target outline

- Inverted V only on lateral faces of the held block so the grass strip remains at the top.
- Replaced the target outline box call with twelve explicit edge lines around the exact selected `1x1x1` cell.

### Animals

- Animal file references now use English filenames, and the sheep's wool-node names are English.
- Animal textures use `Nearest` filtering.
- A successful hit has a 0.5-second per-animal cooldown, applies horizontal knockback only, and triggers a fast escape run.
- Animals use damped water buoyancy and settle calmly at the surface.

## Important source-asset limitation

The supplied `sheep.gltf` contains actual renderable meshes and a texture. `cow.gltf`, `pig.gltf`, and `chicken.gltf` contain animation nodes/channels but **no meshes and no materials or texture images**. Those three files are retained and inspected at startup, but they are not spawned as invisible animals. Only glTF animals with real geometry are spawned. Their missing model geometry/textures must be supplied separately before those species can be rendered faithfully.

The chest files are also animation-only: they contain open/close node animations but no mesh or texture. They are retained and renamed but are not added as textured world blocks by the current chunk renderer.

## Build and run

From the project directory on Windows:

```bat
.\gradlew.bat :core:compileJava
.\gradlew.bat :lwjgl3:run
```

To build all platform modules:

```bat
.\gradlew.bat build
```
