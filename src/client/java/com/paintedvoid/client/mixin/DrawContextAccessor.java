package com.paintedvoid.client.mixin;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.MultiBufferSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Lets the painter draw free-form quads (the 3D block preview). */
@Mixin(GuiGraphics.class)
public interface DrawContextAccessor {
    @Accessor("bufferSource")
    MultiBufferSource.BufferSource paintedvoid$getVertexConsumers();
}
