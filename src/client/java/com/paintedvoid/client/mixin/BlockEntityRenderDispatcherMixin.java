package com.paintedvoid.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.paintedvoid.client.PaintFlag;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Chests, signs, beds etc. are hidden until painted too. */
@Mixin(BlockEntityRenderDispatcher.class)
public class BlockEntityRenderDispatcherMixin {
    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private <E extends BlockEntity> void paintedvoid$hide(E be, float tickProgress, PoseStack matrices,
                                                         MultiBufferSource consumers, CallbackInfo ci) {
        if (!PaintFlag.painted(be.getBlockState().getBlock())) ci.cancel();
    }
}
