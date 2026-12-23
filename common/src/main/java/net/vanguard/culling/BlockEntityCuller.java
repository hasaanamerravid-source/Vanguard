package net.vanguard.culling;

import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import net.vanguard.config.VanguardConfig;

/**
 * Shared block entity culling policy used by both the Fabric-family and NeoForge hooks.
 *
 * <p>The loader mixins only supply the loader-specific extraction signature. Distance culling,
 * occlusion culling, LOD reuse, and the matching counters all live here so the two loaders cannot
 * drift apart.</p>
 */
public final class BlockEntityCuller {
    private BlockEntityCuller() {
    }

    /**
     * Returns true when a block entity should be skipped entirely. Block entities drawn globally
     * (for example off-screen renderers) are never culled here.
     */
    public static boolean shouldCull(BlockEntity blockEntity, boolean globallyRendered, Vec3 cameraPos) {
        if (globallyRendered) {
            return false;
        }
        VanguardConfig config = VanguardConfig.get();
        if (!config.enabled) {
            return false;
        }
        if (isBeyondDistance(blockEntity, cameraPos, config.blockEntityMaxDistance)
                || OcclusionCuller.get().isBlockEntityOccluded(blockEntity, false, cameraPos)) {
            EntityCuller.get().onBlockEntityCulled();
            return true;
        }
        return false;
    }

    /**
     * Returns a reusable cached state, or null when this call is not eligible for LOD reuse.
     * Callers must still validate vanilla's renderer, visibility, and (on NeoForge) frustum checks
     * before using the result, then call {@link #onReused()}.
     */
    public static BlockEntityRenderState reusableState(
            BlockEntity blockEntity,
            ModelFeatureRenderer.CrumblingOverlay breakProgress,
            boolean globallyRendered
    ) {
        if (breakProgress != null || globallyRendered) {
            return null;
        }
        return EntityCuller.get().reusableBlockEntityState(blockEntity);
    }

    /**
     * Validates the vanilla checks that the HEAD injection would otherwise bypass before reusing a
     * cached state. Uses a raw renderer because the mixin only has a {@link BlockEntity} reference.
     */
    @SuppressWarnings({"rawtypes", "unchecked"})
    public static boolean passesRendererChecks(BlockEntity blockEntity, BlockEntityRenderer renderer, Vec3 cameraPos) {
        if (renderer == null || cameraPos == null) {
            return false;
        }
        if (!blockEntity.hasLevel() || !blockEntity.getType().isValid(blockEntity.getBlockState())) {
            return false;
        }
        return !renderer.shouldRenderOffScreen() && renderer.shouldRender(blockEntity, cameraPos);
    }

    public static void onReused() {
        EntityCuller.get().onBlockEntityThrottled();
    }

    public static void store(
            BlockEntity blockEntity,
            BlockEntityRenderState state,
            ModelFeatureRenderer.CrumblingOverlay breakProgress,
            boolean globallyRendered
    ) {
        // Always notify the cache, even for a null result or a bypassed extraction, so stale
        // entries are invalidated instead of being reused later.
        if (breakProgress != null || globallyRendered) {
            EntityCuller.get().invalidateBlockEntityState(blockEntity);
        } else {
            EntityCuller.get().storeBlockEntityState(blockEntity, state);
        }
    }

    private static boolean isBeyondDistance(BlockEntity blockEntity, Vec3 cameraPos, double maxDistance) {
        if (maxDistance <= 0.0 || cameraPos == null) {
            return false;
        }
        BlockPos pos = blockEntity.getBlockPos();
        double dx = pos.getX() + 0.5 - cameraPos.x;
        double dy = pos.getY() + 0.5 - cameraPos.y;
        double dz = pos.getZ() + 0.5 - cameraPos.z;
        return dx * dx + dy * dy + dz * dz > maxDistance * maxDistance;
    }
}
