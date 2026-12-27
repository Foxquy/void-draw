package com.paintedvoid.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.paintedvoid.client.PaintFlag;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Chests, signs, beds etc. are hidden until painted too. */
@Mixin(BlockEntityRenderDispatcher.class)
public class BlockEntityRenderDispatcherMixin {
    @Inject(method = "submit", at = @At("HEAD"), cancellable = true)
    private <S extends BlockEntityRenderState> void paintedvoid$hide(S state, PoseStack matrices,
                                                                  SubmitNodeCollector collector,
                                                                  CameraRenderState camera, CallbackInfo ci) {
        var level = Minecraft.getInstance().level;
        if (level != null && !PaintFlag.painted(level.getBlockState(state.blockPos).getBlock())) ci.cancel();
    }
}
