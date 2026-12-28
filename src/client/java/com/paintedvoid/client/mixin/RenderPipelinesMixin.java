package com.paintedvoid.client.mixin;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.renderer.ShaderDefines;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.pipeline.variant.TerrainRenderPipelineVariant;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Clear (unpainted) blocks look like the sky: you can't see anything behind them.
 *
 * Every clear block is drawn in the "solid" layer, and painted blocks never only there. That layer is drawn
 * first, right after the sky, and here it's changed to write only depth, not colour. It also cuts out
 * see-through texture pixels the way leaves and glass do, so those stay see-through.
 */
@Mixin(RenderPipelines.class)
public class RenderPipelinesMixin {
    @Inject(method = "terrain", at = @At("RETURN"))
    private static void paintedvoid$skyBlocks(RenderPipelines.TerrainParameters params,
                                              CallbackInfoReturnable<RenderPipeline> cir) {
        if (!params.variant().equals(TerrainRenderPipelineVariant.SOLID) || params.wireframe()) return;
        RenderPipeline pipeline = cir.getReturnValue();
        RenderPipelineAccessor solid = (RenderPipelineAccessor) pipeline;
        solid.paintedvoid$setColorTargetStates(List.of(new ColorTargetState(Optional.empty(), 0)));
        solid.paintedvoid$setShaderDefines(pipeline.getShaderDefines().withOverrides(ShaderDefines.builder()
                .define("ALPHA_CUTOUT", TerrainRenderPipelineVariant.CUTOUT.alphaCutoutThreshold()).build()));
    }
}
