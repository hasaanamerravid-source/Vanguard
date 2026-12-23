package net.vanguard.mixin.neoforge;

import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import net.vanguard.culling.BlockEntityCuller;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * NeoForge extends the vanilla block entity extraction entry point with an overload that also
 * receives a culling frustum. The vanilla four-argument method delegates to this overload, so
 * hooking the five-argument method covers both call paths.
 */
@Mixin(BlockEntityRenderDispatcher.class)
public abstract class BlockEntityRenderDispatcherNeoForgeMixin {
    private static final String EXTRACT_METHOD =
            "tryExtractRenderState(Lnet/minecraft/world/level/block/entity/BlockEntity;F"
                    + "Lnet/minecraft/client/renderer/feature/ModelFeatureRenderer$CrumblingOverlay;Z"
                    + "Lnet/minecraft/client/renderer/culling/Frustum;)"
                    + "Lnet/minecraft/client/renderer/blockentity/state/BlockEntityRenderState;";

    @Shadow
    private Vec3 cameraPos;

    @Shadow
    public abstract <E extends BlockEntity, S extends BlockEntityRenderState> BlockEntityRenderer<E, S> getRenderer(E blockEntity);

    @Inject(method = EXTRACT_METHOD, at = @At("HEAD"), cancellable = true)
    private void vanguard$cullOrReuseBlockEntity(BlockEntity blockEntity, float partialTicks,
                                                 ModelFeatureRenderer.CrumblingOverlay breakProgress,
                                                 boolean globallyRendered, Frustum frustum,
                                                 CallbackInfoReturnable<BlockEntityRenderState> cir) {
        if (BlockEntityCuller.shouldCull(blockEntity, globallyRendered, this.cameraPos)) {
            cir.setReturnValue(null);
            return;
        }

        BlockEntityRenderState cached = BlockEntityCuller.reusableState(blockEntity, breakProgress, globallyRendered);
        if (cached != null && this.vanguard$canReuse(blockEntity, frustum)) {
            BlockEntityCuller.onReused();
            cir.setReturnValue(cached);
        }
    }

    @Inject(method = EXTRACT_METHOD, at = @At("RETURN"))
    private void vanguard$cacheBlockEntityState(BlockEntity blockEntity, float partialTicks,
                                                ModelFeatureRenderer.CrumblingOverlay breakProgress,
                                                boolean globallyRendered, Frustum frustum,
                                                CallbackInfoReturnable<BlockEntityRenderState> cir) {
        BlockEntityCuller.store(blockEntity, cir.getReturnValue(), breakProgress, globallyRendered);
    }

    /**
     * Reusing a cached state at HEAD would bypass NeoForge's frustum check and vanilla's renderer
     * checks, so replay them before accepting the cache hit.
     */
    @SuppressWarnings({"rawtypes", "unchecked"})
    private boolean vanguard$canReuse(BlockEntity blockEntity, Frustum frustum) {
        BlockEntityRenderer renderer = this.getRenderer(blockEntity);
        if (!BlockEntityCuller.passesRendererChecks(blockEntity, renderer, this.cameraPos)) {
            return false;
        }
        return frustum == null || frustum.isVisible(renderer.getRenderBoundingBox(blockEntity));
    }
}
