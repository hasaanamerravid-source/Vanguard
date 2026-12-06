# Changelog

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
