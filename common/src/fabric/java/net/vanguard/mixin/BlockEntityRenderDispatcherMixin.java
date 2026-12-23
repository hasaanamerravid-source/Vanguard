package net.vanguard.mixin;

import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import net.vanguard.culling.BlockEntityCuller;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockEntityRenderDispatcher.class)
public abstract class BlockEntityRenderDispatcherMixin {
    @Shadow
    private Vec3 cameraPos;

    @Shadow
    public abstract <E extends BlockEntity, S extends BlockEntityRenderState> BlockEntityRenderer<E, S> getRenderer(E blockEntity);

    @Inject(method = "tryExtractRenderState", at = @At("HEAD"), cancellable = true)
    private void vanguard$cullOrReuseBlockEntity(BlockEntity blockEntity, float partialTicks,
                                                 ModelFeatureRenderer.CrumblingOverlay breakProgress,
                                                 boolean globallyRendered,
                                                 CallbackInfoReturnable<BlockEntityRenderState> cir) {
        if (BlockEntityCuller.shouldCull(blockEntity, globallyRendered, this.cameraPos)) {
            cir.setReturnValue(null);
            return;
        }

        BlockEntityRenderState cached = BlockEntityCuller.reusableState(blockEntity, breakProgress, globallyRendered);
        if (cached != null
                && BlockEntityCuller.passesRendererChecks(blockEntity, this.getRenderer(blockEntity), this.cameraPos)) {
            BlockEntityCuller.onReused();
            cir.setReturnValue(cached);
        }
    }

    @Inject(method = "tryExtractRenderState", at = @At("RETURN"))
    private void vanguard$cacheBlockEntityState(BlockEntity blockEntity, float partialTicks,
                                                ModelFeatureRenderer.CrumblingOverlay breakProgress,
                                                boolean globallyRendered,
                                                CallbackInfoReturnable<BlockEntityRenderState> cir) {
        BlockEntityCuller.store(blockEntity, cir.getReturnValue(), breakProgress, globallyRendered);
    }
}
