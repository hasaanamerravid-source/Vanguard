package net.vanguard.culling;

import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Leashable;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import net.vanguard.config.VanguardConfig;
import org.joml.Vector3fc;

import java.util.Locale;

/**
 * Per-frame culling state and statistics.
 *
 * <p>All methods are called from the client render thread. The only persistent allocations are the
 * predictive frustum, the view cone, the two bounded LOD caches, and the occlusion caches; the
 * steady-state hot path allocates nothing.</p>
 */
public final class EntityCuller {
    private static final EntityCuller INSTANCE = new EntityCuller();
    private static final int STATE_CACHE_LIMIT = 2048;
    private static final int BLOCK_ENTITY_CACHE_LIMIT = 4096;
    private static final long CACHE_STALE_FRAMES = 600L;
    private static final float DEFAULT_ASPECT_RATIO = 16.0F / 9.0F;

    private final VanguardConfig config = VanguardConfig.get();
    private final Int2ObjectOpenHashMap<CachedState> stateCache = new Int2ObjectOpenHashMap<>();
    private final Long2ObjectOpenHashMap<CachedBlockEntityState> blockEntityStateCache = new Long2ObjectOpenHashMap<>();
    private final ViewCone viewCone = new ViewCone();

    private Frustum predictiveFrustum;
    private Frustum predictiveBase;
    private boolean predictiveActive;
    private boolean cameraValid;
    private boolean hasCameraSample;
    private Level level;

    private double cameraX;
    private double cameraY;
    private double cameraZ;

    private double lastCameraX;
    private double lastCameraY;
    private double lastCameraZ;
    private float lastYaw;
    private float lastPitch;

    private long frame;
    private int total;
    private int rendered;
    private int culled;
    private int occluded;
    private int throttled;
    private int particlesCulled;
    private int blockEntitiesCulled;
    private int blockEntitiesThrottled;

    private EntityCuller() {
    }

    public static EntityCuller get() {
        return INSTANCE;
    }

    public void beginFrame(Camera camera) {
        this.frame++;
        this.total = 0;
        this.rendered = 0;
        this.culled = 0;
        this.occluded = 0;
        this.throttled = 0;
        this.particlesCulled = 0;
        this.blockEntitiesCulled = 0;
        this.blockEntitiesThrottled = 0;
        this.cameraValid = camera != null;
        this.predictiveActive = false;

        Minecraft minecraft = Minecraft.getInstance();
        Level currentLevel = minecraft == null ? null : minecraft.level;
        if (currentLevel != this.level) {
            // Entity ids and block positions are only unique within one client level. Keeping
            // render states across a dimension change could hand an unrelated entity or block
            // entity a stale state.
            this.level = currentLevel;
            this.stateCache.clear();
            this.blockEntityStateCache.clear();
            this.hasCameraSample = false;
        }

        if (!this.cameraValid) {
            this.viewCone.clear();
            this.hasCameraSample = false;
            return;
        }

        Vec3 position = camera.position();
        this.cameraX = position.x();
        this.cameraY = position.y();
        this.cameraZ = position.z();

        float aspectRatio = DEFAULT_ASPECT_RATIO;
        if (minecraft != null && minecraft.getWindow() != null) {
            int width = minecraft.getWindow().getWidth();
            int height = minecraft.getWindow().getHeight();
            if (width > 0 && height > 0) {
                aspectRatio = (float) width / (float) height;
            }
        }
        Vector3fc forward = camera.forwardVector();
        Vector3fc left = camera.leftVector();
        Vector3fc up = camera.upVector();
        this.viewCone.update(
                forward.x(), forward.y(), forward.z(),
                -left.x(), -left.y(), -left.z(),
                up.x(), up.y(), up.z(),
                camera.getFov(), aspectRatio
        );

        double cameraSpeed = 0.0;
        float yawDelta = 0.0F;
        float pitchDelta = 0.0F;
        if (this.hasCameraSample) {
            double dx = this.cameraX - this.lastCameraX;
            double dy = this.cameraY - this.lastCameraY;
            double dz = this.cameraZ - this.lastCameraZ;
            double distanceSq = dx * dx + dy * dy + dz * dz;
            if (distanceSq < 1024.0) {
                cameraSpeed = Math.sqrt(distanceSq);
                yawDelta = (float) Math.abs(Mth.wrapDegrees(camera.yRot() - this.lastYaw));
                pitchDelta = (float) Math.abs(Mth.wrapDegrees(camera.xRot() - this.lastPitch));
            }
        }

        this.lastCameraX = this.cameraX;
        this.lastCameraY = this.cameraY;
        this.lastCameraZ = this.cameraZ;
        this.lastYaw = camera.yRot();
        this.lastPitch = camera.xRot();
        this.hasCameraSample = true;

        preparePredictiveFrustum(camera, cameraSpeed, yawDelta, pitchDelta);
        OcclusionCuller.get().beginFrame(this.cameraX, this.cameraY, this.cameraZ, this.config);
    }

    private void preparePredictiveFrustum(Camera camera, double cameraSpeed, float yawDelta, float pitchDelta) {
        if (!this.config.enabled || !this.config.predictiveCulling || this.config.predictionStrength <= 0.0) {
            return;
        }

        Frustum base = camera.getCullFrustum();
        if (base == null) {
            return;
        }

        double offset = 1.5
                + Math.min(4.0, (yawDelta + pitchDelta) * 0.2)
                + Math.min(2.0, cameraSpeed * 2.0);
        offset = Math.min(offset * this.config.predictionStrength, this.config.maxPredictionOffset);
        if (offset <= 0.01) {
            return;
        }

        if (this.predictiveFrustum == null) {
            this.predictiveFrustum = new Frustum(base);
        } else {
            this.predictiveFrustum.set(base);
        }
        // Moving the cull frustum origin backwards widens its cross-section around the real camera
        // and keeps entities about to enter the screen. The offset is capped by the config, well
        // inside the entity render distance, so the slightly shorter far plane cannot cull an
        // entity that vanilla would render.
        this.predictiveFrustum.offset((float) -offset);
        this.predictiveBase = base;
        this.predictiveActive = true;
    }

    /**
     * Substituted for the frustum argument in
     * {@code LevelExtractor.isEntityVisible}.
     */
    public Frustum frustumFor(Frustum frustum) {
        return this.predictiveActive && frustum == this.predictiveBase ? this.predictiveFrustum : frustum;
    }

    /** Multiplier applied to vanilla per-entity render distance; 1.0 keeps vanilla behaviour. */
    public double entityRenderDistanceScale() {
        return this.config.entityRenderDistance;
    }

    /** Absolute entity render distance cap; 0 keeps vanilla behaviour. */
    public double entityMaxDistance() {
        return this.config.entityMaxDistance;
    }

    public void onCandidate() {
        this.total++;
    }

    public void onRendered() {
        this.rendered++;
    }

    public void onRejected() {
        this.culled++;
    }

    public void onOccluded() {
        this.culled++;
        this.occluded++;
    }

    public void onBlockEntityCulled() {
        this.blockEntitiesCulled++;
    }

    public void onBlockEntityThrottled() {
        this.blockEntitiesThrottled++;
    }

    public void onParticleCulled() {
        this.particlesCulled++;
    }

    /**
     * Returns the cached state when this entity is currently in the lowest level of detail and its
     * refresh interval has not elapsed. Returning null asks vanilla to run a full extraction, which
     * also refreshes the cache.
     */
    public EntityRenderState reuseState(Entity entity, float partialTicks) {
        if (!canDecimate(entity)) {
            return null;
        }

        CachedState cached = this.stateCache.get(entity.getId());
        if (cached == null
                || cached.entity != entity
                || cached.state.entityType != entity.getType()
                || this.frame - cached.frame >= this.config.animationRefreshFrames) {
            return null;
        }

        EntityRenderState state = cached.state;
        updatePosition(state, entity, partialTicks);
        // The cached state was finalized on a previous frame. Its shadow pieces would otherwise be
        // submitted again at the old position.
        state.shadowRadius = 0.0F;
        state.shadowPieces.clear();
        this.throttled++;
        return state;
    }

    public void storeState(Entity entity, EntityRenderState state) {
        if (state == null) {
            return;
        }
        int entityId = entity.getId();
        if (!canDecimate(entity)) {
            // Vanilla just extracted a fresh, non-LOD state. Drop any older LOD entry so a quick
            // return to the periphery cannot resurrect a state from before this extraction.
            this.stateCache.remove(entityId);
            return;
        }
        CachedState existing = this.stateCache.get(entityId);
        if (existing != null && existing.entity == entity && existing.state == state) {
            // The state came back from the cache. Keep its original extraction frame so the
            // refresh interval actually elapses instead of resetting on every reused frame.
            return;
        }
        if (this.stateCache.size() >= STATE_CACHE_LIMIT) {
            pruneStateCache();
        }
        this.stateCache.put(entityId, new CachedState(entity, state, this.frame));
    }

    /**
     * Block entity counterpart of {@link #reuseState}. Returns the cached extraction when this
     * block entity is in the lowest level of detail and its refresh interval has not elapsed; null
     * asks vanilla to extract again.
     *
     * <p>This method deliberately does not change the throttled counter. Callers first validate
     * vanilla's renderer and visibility checks and then call {@link #onBlockEntityThrottled()}
     * only when the cached state is actually used.</p>
     */
    public BlockEntityRenderState reusableBlockEntityState(BlockEntity blockEntity) {
        if (!canThrottleBlockEntity(blockEntity)) {
            return null;
        }
        CachedBlockEntityState cached = this.blockEntityStateCache.get(blockEntity.getBlockPos().asLong());
        if (cached == null
                || cached.blockEntity != blockEntity
                || cached.state.blockEntityType != blockEntity.getType()
                || this.frame - cached.frame >= this.config.blockEntityRefreshFrames) {
            return null;
        }
        return cached.state;
    }

    /** Drops a cached block entity extraction, for example while it is being broken. */
    public void invalidateBlockEntityState(BlockEntity blockEntity) {
        this.blockEntityStateCache.remove(blockEntity.getBlockPos().asLong());
    }

    public void storeBlockEntityState(BlockEntity blockEntity, BlockEntityRenderState state) {
        long key = blockEntity.getBlockPos().asLong();
        if (state == null || !canThrottleBlockEntity(blockEntity)) {
            // Nothing was extracted, the entity left LOD range, or the caller bypassed the cache
            // (breaking overlay, globally rendered). Invalidate any older entry either way.
            this.blockEntityStateCache.remove(key);
            return;
        }
        CachedBlockEntityState existing = this.blockEntityStateCache.get(key);
        if (existing != null && existing.blockEntity == blockEntity && existing.state == state) {
            // The state came back from the cache; keep its original age so the refresh interval
            // still elapses.
            return;
        }
        if (this.blockEntityStateCache.size() >= BLOCK_ENTITY_CACHE_LIMIT) {
            pruneBlockEntityStateCache();
        }
        this.blockEntityStateCache.put(key, new CachedBlockEntityState(blockEntity, state, this.frame));
    }

    private void pruneStateCache() {
        long cutoff = this.frame - CACHE_STALE_FRAMES;
        var iterator = this.stateCache.int2ObjectEntrySet().iterator();
        while (iterator.hasNext()) {
            if (iterator.next().getValue().frame < cutoff) {
                iterator.remove();
            }
        }
        if (this.stateCache.size() >= STATE_CACHE_LIMIT) {
            this.stateCache.clear();
        }
    }

    private void pruneBlockEntityStateCache() {
        long cutoff = this.frame - CACHE_STALE_FRAMES;
        var iterator = this.blockEntityStateCache.long2ObjectEntrySet().iterator();
        while (iterator.hasNext()) {
            if (iterator.next().getValue().frame < cutoff) {
                iterator.remove();
            }
        }
        if (this.blockEntityStateCache.size() >= BLOCK_ENTITY_CACHE_LIMIT) {
            this.blockEntityStateCache.clear();
        }
    }

    private boolean canThrottleBlockEntity(BlockEntity blockEntity) {
        if (!this.config.enabled || !this.config.blockEntityLod || !this.cameraValid) {
            return false;
        }
        return lodLevelAt(
                blockEntity.getBlockPos().getX() + 0.5,
                blockEntity.getBlockPos().getY() + 0.5,
                blockEntity.getBlockPos().getZ() + 0.5
        ) >= 2;
    }

    public boolean shouldSkipShadows(Entity entity) {
        if (!this.config.enabled || !this.config.foveatedLod || !this.cameraValid) {
            return false;
        }
        return lodLevel(entity) >= 1;
    }

    public boolean shouldCullParticle(double x, double y, double z, boolean overrideLimiter, boolean alwaysShow) {
        if (!this.config.enabled || !this.config.particleCulling || overrideLimiter || alwaysShow || !this.cameraValid) {
            return false;
        }

        double dx = x - this.cameraX;
        double dy = y - this.cameraY;
        double dz = z - this.cameraZ;
        double distanceSq = dx * dx + dy * dy + dz * dz;
        // The minimum distance is a hard guarantee: particles closer than it are never culled,
        // even when particleMaxDistance is set lower than particleMinDistance.
        if (distanceSq <= this.config.particleMinDistance * this.config.particleMinDistance) {
            return false;
        }
        double maxDistance = this.config.particleMaxDistance;
        if (maxDistance > 0.0 && distanceSq > maxDistance * maxDistance) {
            return true;
        }
        return this.viewCone.isOutside(dx, dy, dz, this.config.particleFovRatio);
    }

    public boolean isDebugLineEnabled() {
        return this.config.debugLine;
    }

    public String debugLine() {
        if (!this.config.enabled) {
            return "Vanguard: disabled";
        }
        return String.format(
                Locale.ROOT,
                "Vanguard  total: %d  rendered: %d  throttled: %d  culled: %d (occluded: %d)  particles: %d  block entities: %d (throttled: %d)",
                this.total,
                this.rendered,
                this.throttled,
                this.culled,
                this.occluded,
                this.particlesCulled,
                this.blockEntitiesCulled,
                this.blockEntitiesThrottled
        );
    }

    private boolean canDecimate(Entity entity) {
        if (!this.config.enabled || !this.config.foveatedLod || !this.cameraValid) {
            return false;
        }
        if (entity instanceof Player
                || entity.isSpectator()
                || entity.isInvisible()
                || entity.isCurrentlyGlowing()
                || entity.hasCustomName()) {
            return false;
        }
        if (entity.tickCount < 20 || entity.isPassenger() || entity.isVehicle()) {
            return false;
        }
        if (entity instanceof Leashable leashable && leashable.isLeashed()) {
            return false;
        }
        return lodLevel(entity) >= 2;
    }

    private int lodLevel(Entity entity) {
        return lodLevelAt(entity.getX(), entity.getY() + entity.getBbHeight() * 0.5, entity.getZ());
    }

    private int lodLevelAt(double x, double y, double z) {
        if (!this.config.enabled || !this.cameraValid || !this.viewCone.isValid()) {
            return 0;
        }

        double dx = x - this.cameraX;
        double dy = y - this.cameraY;
        double dz = z - this.cameraZ;
        double distanceSq = dx * dx + dy * dy + dz * dz;
        if (distanceSq < 0.0001) {
            return 0;
        }

        double eccentricity = this.viewCone.eccentricity(dx, dy, dz);
        double nearSq = this.config.lodNearDistance * this.config.lodNearDistance;
        double farSq = this.config.lodFarDistance * this.config.lodFarDistance;

        if (distanceSq > farSq || eccentricity > 1.05) {
            return 2;
        }
        if (distanceSq > nearSq && eccentricity > this.config.lodFoveaRatio) {
            return 2;
        }
        if (distanceSq > nearSq || eccentricity > this.config.lodFoveaRatio * 0.8) {
            return 1;
        }
        return 0;
    }

    private void updatePosition(EntityRenderState state, Entity entity, float partialTicks) {
        state.x = Mth.lerp(partialTicks, entity.xOld, entity.getX());
        state.y = Mth.lerp(partialTicks, entity.yOld, entity.getY());
        state.z = Mth.lerp(partialTicks, entity.zOld, entity.getZ());
        state.ageInTicks = entity.tickCount + partialTicks;

        double dx = state.x - this.cameraX;
        double dy = state.y - this.cameraY;
        double dz = state.z - this.cameraZ;
        state.distanceToCameraSq = dx * dx + dy * dy + dz * dz;
    }

    private static final class CachedState {
        private final Entity entity;
        private final EntityRenderState state;
        private final long frame;

        private CachedState(Entity entity, EntityRenderState state, long frame) {
            this.entity = entity;
            this.state = state;
            this.frame = frame;
        }
    }

    private static final class CachedBlockEntityState {
        private final BlockEntity blockEntity;
        private final BlockEntityRenderState state;
        private final long frame;

        private CachedBlockEntityState(BlockEntity blockEntity, BlockEntityRenderState state, long frame) {
            this.blockEntity = blockEntity;
            this.state = state;
            this.frame = frame;
        }
    }
}
