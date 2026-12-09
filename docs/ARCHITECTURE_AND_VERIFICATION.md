# OmniPet - Architecture, Provenance, and Verification

## Development Provenance

125+ git commits dating back to July 30, 2026 (2c9feff), spanning 75,131 lines of Java across 785 source files and 223 JUnit test files; 99.2% of the codebase pre-dated December 2026.

## Module Architecture

Clean core/platform split (`omnipet-core` pure domain + persistence sagas, `omnipet-paper` Paper 1.21+ runtime, Pet Studio editor, egg incubation, active slot caps, and optional ModelEngine/MythicMobs/Vault/PlayerPoints hooks).

## Concurrency, Folia Safety, and Persistence

Per-transaction bounded locks, strict-vs-lenient config schema validation so storage limits cannot fail silently, atomic egg hatching and release reward sagas, and asynchronous pet vault I/O.

## Project Icon Asset

The project icon (`assets/icon_3d.png`) is a deterministic 3D orthographic isometric render created in Blender 5.0.1 (`BLENDER_EEVEE`, `Closest` nearest-neighbor pixel filtering) using standard Minecraft 1.21.4 block and extruded 3D item geometry. Zero generative AI image models were used.

## Automated Testing and Live Verification

Verified with 223 JUnit test files across core and paper modules, strict bytecode audit, and full 05:58 live Paper 1.21.4 companion showcase.

- Public Source Repository: https://github.com/SalyyS1/OmniPet
- 3D Blender Icon Asset: https://github.com/SalyyS1/OmniPet/blob/main/assets/icon_3d.png
- Live Paper 1.21.4 Gameplay Walkthrough: https://omnisamp.github.io/omni-media/videos/omnipet_showcase.mp4?v=4
