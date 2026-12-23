# Changelog

## 1.3.0+26.4.1

New version for Minecraft 26.4.1. Every optimization from 1.2.0 is kept; this release fixes
several LOD and culling edge cases, adds an absolute entity distance cap, and refreshes the
toolchain and build pipeline.

### 26.4.1 port and toolchain

- Built against Minecraft 26.4.1, Fabric Loom 1.20.2, NeoForge 26.4.1.5-beta, ModDevGradle
  2.0.151, Cloth Config 26.4.173, ModMenu 22.0.0-rc.3, and JUnit 6.1.3. Fabric Loader 0.20.1
  and Java 25 are unchanged.
- Added a Gradle 9.9.4 wrapper; CI now builds and tests through `./gradlew` and uses current
  releases of `actions/checkout`, `actions/setup-java`, `gradle/actions/setup-gradle`, and
  `actions/upload-artifact`.
- Metadata now requires Minecraft 26.4.1+, NeoForge 26.4.1.0-beta+, and Cloth Config 26.4+.

### New features

- **Entity max distance** (`entityMaxDistance`, default 0 = off, range 0-512 blocks): entities
  farther than this many blocks are not rendered. Works alongside `entityRenderDistance`; both
  only remove entities vanilla already accepted.
- **Self-repairing config**: saves write a temporary sibling file and atomically replace
  `vanguard.json`. A missing, empty, or malformed file is rewritten with defaults, and a
  malformed file is preserved as `vanguard.json.broken`.
- The config screen exposes the new entity distance cap, and `entityRenderDistance` is labelled
  "Entity Render Distance Scale" so the two controls are not confused.

### Bug fixes

- **Entity LOD refresh was never reached.** Reusing a cached entity render state called the
  cache-store hook again and reset its timestamp every frame, so the configured
  `animationRefreshFrames` interval never elapsed. Reused states now keep their original
  extraction frame and refresh as configured.
- **Particles were over-culled on wide windows.** Particle culling used a circular cone based
  only on the vertical FOV, hiding particles that were clearly on screen at the left and right
  edges. Culling now uses the camera's aspect-aware view pyramid. LOD eccentricity uses the
  same normalized screen-space model.
- **Minimum particle distance was not guaranteed.** When `particleMaxDistance` was lower than
  `particleMinDistance`, close particles could be culled. Particles inside the minimum
  distance are now always kept.
- **LOD caches could reuse the wrong object.** Entity LOD, block entity LOD, and occlusion
  caches now verify the actual entity or block entity instance, not just a reused id, block
  position, or type. Entity occlusion samples also check bounding-box size, and all LOD caches
  clear when the client changes level. Entries are also invalidated when an entity or block
  entity leaves LOD range, is being broken, is drawn globally, or produces no extraction, so a
  quick return to the periphery cannot reuse an older state.
- **Cached block entity states could bypass visibility checks.** Reuse now re-validates the
  renderer, block state, and `shouldRender` result on Fabric/Quilt, plus NeoForge's frustum
  check. Globally rendered block entities are no longer removed by distance or occlusion
  culling.
- **Debug profiles could be lost.** Registering the Vanguard debug entry now copies every
  existing debug profile instead of rebuilding the map from only DEFAULT and PERFORMANCE.

### Performance and code quality

- Particle and LOD cone tests use precomputed camera-basis dot products with no per-particle
  square roots or `acos` calls.
- LOD caches prune stale entries instead of clearing the whole cache when they reach their
  limit, avoiding periodic refresh cliffs.
- Fabric and NeoForge block entity hooks now share one `BlockEntityCuller` policy.
- Added JUnit tests for the aspect-aware view cone, including edge cases for widescreen
  windows, behind-camera particles, invalid input, and FOV ratios.

## 1.2.0+26.4

New version for Minecraft 26.4 (Deep Freeze). Every optimization from 1.1.0 is kept; this
updates the mod for 26.4's rewritten debug screen and client registries and adds block
entity LOD.

### 26.4 port

- Built against Minecraft 26.4, Fabric Loom 1.19.7, NeoForge 26.4.0.0-beta and Cloth Config
  26.3.161. Fabric Loader 0.20.1 is unchanged.
- The debug line now integrates with 26.4's grouped debug screen: it is registered through
  the `DEBUG_SCREEN_ENTRY` client registry and displayed in the `MISC` group (previously a
  flat line). The default and performance profiles still enable it.

### New optimization

- **Block entity LOD** (`blockEntityLod`, on by default; `blockEntityRefreshFrames`, default 4,
  range 2-20): peripheral and distant block entities reuse their extracted render state for
  a few frames instead of being re-extracted every frame. The cache is keyed by block
  position and validated against the block entity type; block entities being broken or
  drawn globally always update. The F3 line reports the throttled subset as
  `block entities: N (throttled: M)`.

## 1.1.0+26.3

New version for Minecraft 26.3. Every optimization from 1.0.1 is kept; this adds an in-game
configuration menu and three optional render-distance controls, all off-by-default-parity-safe.

### Config menu

- **Cloth Config API is now a required dependency.** A config screen is available in-game:
  on Fabric/Quilt through ModMenu, on NeoForge through the mod list's Config button. It exposes
  every `vanguard.json` key, applies and saves on close, re-clamps values, and writes back the
  same file. A `vanguard` `en_us` lang set is included.
- `VanguardConfig` gains `save()`, `reload()`, `resetToDefaults()`, `copyInto(...)`, `validate()`,
  and a public `configPath()`. Invalid or non-finite values still fall back to defaults and clamp.

### New optimizations (all default to vanilla behaviour)

- `particleMaxDistance` (0 = off): particles spawned farther than this many blocks are not spawned.
- `entityRenderDistance` (1.0 = off, range 0.25-1.0): scales vanilla per-entity render distance
  down, culling distant entities earlier. Visual only; nothing vanilla would render is added.
- `blockEntityMaxDistance` (0 = off): block entities farther than this many blocks are not rendered.

## 1.0.1+26.3

Maintenance release. Rebuilt against the current toolchain; no behavioral changes.

## 1.0.0+26.3

Initial release for Minecraft 26.3.
