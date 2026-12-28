package com.paintedvoid.client.mixin;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import java.util.List;
import net.minecraft.client.renderer.ShaderDefines;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(RenderPipeline.class)
public interface RenderPipelineAccessor {
    @Accessor("colorTargetStates") @Mutable void paintedvoid$setColorTargetStates(List<ColorTargetState> states);
    @Accessor("shaderDefines") @Mutable void paintedvoid$setShaderDefines(ShaderDefines v);
}
