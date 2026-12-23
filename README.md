# Vanguard

Vanguard is a client-side rendering optimization mod for Minecraft 26.4.1. It reduces the
amount of work spent on entities, block entities, and particles that are invisible,
barely visible, or far outside the center of the screen.

Vanguard is available for Fabric, Quilt, and NeoForge. It is client-only; installing it on
a server has no effect.

## Features

- **Predictive frustum culling.** The entity frustum is extended backwards along the view
  direction based on camera movement and rotation, so entities entering the screen are
  already inside the cull volume. The extension is capped and scaled by rotation speed and
  movement speed.
- **Screen-space foveated LOD.** Entities far from the center of the screen or beyond the
  near-distance threshold use a cached render state. Animation and render-state extraction
  are refreshed every few frames rather than every frame. Distant peripheral entities also
  skip shadow rendering.
- **Occlusion culling.** Entities and block entities are tested with a conservative,
  allocation-free voxel walk from the camera. A target is hidden only when every sample ray
  is stopped by a full opaque block. Glass, leaves, fences, fluids, and the target's own
  block do not count as occluders. Results are cached briefly and the number of tests per
  frame is budgeted.
- **Block entity LOD.** Peripheral and distant block entities reuse their extracted render
  state for a few frames, so signs, chests, banners and other expensive block entity
  renderers are not re-extracted every frame. Block entities that are being broken or are
  drawn globally always update.
- **Particle culling.** Particles beyond a minimum distance that fall outside the configured
  field-of-view limit are not spawned. The test uses the camera's full view pyramid, including
  the aspect-ratio-dependent horizontal FOV, so visible particles at the sides of wide windows
  are kept.
- **Entity distance controls.** `entityRenderDistance` scales vanilla's per-entity render
  distance, and `entityMaxDistance` adds an optional absolute cap in blocks.
- **F3 debug line.** The overlay reports total candidates, rendered entities, LOD-throttled
  entities, culled entities (including the occluded subset), culled particles, and culled
  block entities for the current frame.
- **Self-repairing config.** Saves are atomic. A malformed `vanguard.json` is copied to
  `vanguard.json.broken` and replaced with a valid default file on the next launch.

## Requirements

| Component | Version |
| --- | --- |
| Minecraft | 26.4.1 |
| Java | 25 |
| Fabric Loader | 0.20.1 or newer |
| Quilt Loader | Any loader that supports Fabric mods |
| NeoForge | 26.4.1.0-beta or newer |

Cloth Config API (`cloth-config` on Fabric/Quilt, `cloth_config` on NeoForge, version 26.4 or newer) is a required dependency. No Fabric API or QSL dependency is required otherwise. ModMenu 22.0.0-rc.3 or newer on Fabric/Quilt is optional and provides the config button.

## Installation

1. Install the loader for your platform.
2. Place the matching jar in the instance's `mods` directory:

   - `vanguard-fabric-1.3.0+26.4.1.jar`
   - `vanguard-quilt-1.3.0+26.4.1.jar`
   - `vanguard-neoforge-1.3.0+26.4.1.jar`

3. Start the client.

The Quilt build uses the Fabric metadata format and a `ClientModInitializer` entry point,
because Quilt Loader loads Fabric-format mods natively.

## Configuration

The first launch writes `config/vanguard.json`. There are two ways to change it:

- **In-game config menu.** Vanguard adds a Cloth Config screen. On Fabric and Quilt, open it
  through ModMenu (if installed); on NeoForge, use the **Config** button in the mod list. The
  screen exposes every key below, applies and saves on close, and re-clamps values.
- **Edit the file.** Edit `config/vanguard.json` and restart the client; invalid or non-finite
  values are clamped to the ranges below. Saves replace the file atomically. If the file cannot
  be parsed, Vanguard keeps a copy as `vanguard.json.broken` and writes a valid default file.

Cloth Config API is a required dependency of this version.

| Key | Default | Range | Effect |
| --- | --- | --- | --- |
| `enabled` | `true` | | Master switch for all optimizations. |
| `predictiveCulling` | `true` | | Enables the extended entity frustum. |
| `predictionStrength` | `1.0` | 0.0–4.0 | Multiplier for the prediction offset. |
| `maxPredictionOffset` | `6.0` | 0.0–16.0 | Maximum backward frustum offset in blocks. |
| `occlusionCulling` | `true` | | Enables entity occlusion tests. |
| `occlusionBudget` | `24` | 0–128 | Maximum entity occlusion tests per frame. |
| `occlusionCacheMillis` | `120` | 0–2000 | How long an occlusion result is reused. |
| `occlusionMinDistance` | `4.0` | 0.0–32.0 | Targets closer than this are never occlusion-culled. |
| `occlusionMaxDistance` | `96.0` | 16.0–256.0 | Targets farther than this are never occlusion-culled. |
| `blockEntityOcclusion` | `true` | | Enables block entity occlusion tests. |
| `blockEntityOcclusionBudget` | `32` | 0–128 | Maximum block entity occlusion tests per frame. |
| `foveatedLod` | `true` | | Enables LOD state caching and shadow skipping. |
| `lodNearDistance` | `24.0` | 4.0–128.0 | Distance where LOD begins. |
| `lodFarDistance` | `64.0` | `lodNearDistance`–256.0 | Distance where the lowest LOD begins. |
| `lodFoveaRatio` | `0.7` | 0.1–2.0 | Normalized screen-space eccentricity where peripheral LOD begins (0 is the center, 1 is the nearest screen edge). |
| `animationRefreshFrames` | `4` | 2–20 | Frame interval between full render-state extractions for LOD entities. |
| `particleCulling` | `true` | | Enables particle culling. |
| `particleMinDistance` | `12.0` | 0.0–64.0 | Particles closer than this are never culled, even when `particleMaxDistance` is lower. |
| `particleFovRatio` | `1.0` | 0.1–3.0 | View-pyramid size relative to the window; 1.0 keeps particles inside the screen's view pyramid, while larger values allow more off-screen particles. |
| `particleMaxDistance` | `0.0` | 0.0–256.0 | Particles beyond this distance (and past the minimum distance) are not spawned; 0 keeps vanilla behaviour. |
| `entityRenderDistance` | `1.0` | 0.25–1.0 | Scales vanilla per-entity render distance down; 1.0 keeps vanilla behaviour. |
| `entityMaxDistance` | `0.0` | 0.0–512.0 | Entities farther than this many blocks are not rendered; 0 keeps vanilla behaviour. |
| `blockEntityLod` | `true` | | Enables render-state reuse for peripheral and distant block entities. |
| `blockEntityRefreshFrames` | `4` | 2–20 | Frame interval between full block entity render-state extractions at low LOD. |
| `blockEntityMaxDistance` | `0.0` | 0.0–256.0 | Block entities farther than this many blocks are not rendered; 0 keeps vanilla behaviour. Globally rendered block entities are never culled by this setting. |
| `debugLine` | `true` | | Adds the Vanguard line to the F3 overlay. |

Players, spectators, invisible or glowing entities, named entities, leashed entities,
vehicles, passengers, and entities the local player is riding are excluded from LOD and
occlusion culling.

## F3 overlay

The Vanguard line has this form:

```text
Vanguard  total: 128  rendered: 104  throttled: 9  culled: 24 (occluded: 11)  particles: 37  block entities: 6 (throttled: 2)
```

`total` counts entities that reached the vanilla visibility test. `rendered` and `culled`
partition that total after Vanguard's occlusion test. `throttled` counts entities that
reused a cached LOD render state. The particle and block entity counters are independent
of the entity totals; the block entity `throttled` count is the subset whose extraction
was reused from the LOD cache.

## Building

Java 25 is required; the repository includes a Gradle 9.9.4 wrapper. From the repository root:

```bash
./gradlew :fabric:build :quilt:build :neoforge:build
./gradlew :fabric:test
```

Artifacts:

- `fabric/build/libs/vanguard-fabric-1.3.0+26.4.1.jar`
- `quilt/build/libs/vanguard-quilt-1.3.0+26.4.1.jar`
- `neoforge/build/libs/vanguard-neoforge-1.3.0+26.4.1.jar`

The build targets Minecraft 26.4.1 with Fabric Loom 1.20.2, NeoForge 26.4.1.5-beta,
ModDevGradle 2.0.151, Cloth Config 26.4.173, ModMenu 22.0.0-rc.3, and JUnit 6.1.3. The common
source set lives in `common/src/main/java`. Fabric and Quilt hooks are in `common/src/fabric`,
NeoForge hooks are in `neoforge/src/main/java`, and unit tests are in `fabric/src/test/java`.

## License

MIT. See [LICENSE](LICENSE).

Copyright (c) 2026 Hasaan Amer.
