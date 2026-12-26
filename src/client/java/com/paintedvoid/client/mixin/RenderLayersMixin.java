package com.paintedvoid.client.mixin;

import com.paintedvoid.client.PaintFlag;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Clear blocks go in the "solid" layer, which only blocks the view (see SkyBlocks).
 * Painted blocks can have see-through pixels, so they're drawn as cutout (or stay translucent).
 */
@Mixin(ItemBlockRenderTypes.class)
public class RenderLayersMixin {
    @Inject(method = "getChunkRenderType", at = @At("RETURN"), cancellable = true)
    private static void paintedvoid$layer(BlockState state, CallbackInfoReturnable<RenderType> cir) {
        if (com.paintedvoid.client.SeeThrough.VANILLA.get()) return;
        cir.setReturnValue(paintedvoid$pick(state, cir.getReturnValue()));
    }

    /** Pistons and falling blocks too. */
    @Inject(method = "getMovingBlockRenderType", at = @At("RETURN"), cancellable = true)
    private static void paintedvoid$movingLayer(BlockState state, CallbackInfoReturnable<RenderType> cir) {
        cir.setReturnValue(paintedvoid$pick(state, cir.getReturnValue()));
    }

    private static RenderType paintedvoid$pick(BlockState state, RenderType vanilla) {
        if (!PaintFlag.painted(state.getBlock())) return RenderType.solid();
        return vanilla == RenderType.solid() ? RenderType.cutoutMipped() : vanilla;
    }

    /** Painted liquids can be see-through (lava too), so every liquid is drawn translucent. */
    @Inject(method = "getRenderLayer", at = @At("RETURN"), cancellable = true)
    private static void paintedvoid$translucentFluids(FluidState state, CallbackInfoReturnable<RenderType> cir) {
        cir.setReturnValue(RenderType.translucent());
    }
}
