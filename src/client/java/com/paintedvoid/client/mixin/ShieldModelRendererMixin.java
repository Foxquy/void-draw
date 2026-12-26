package com.paintedvoid.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.paintedvoid.PaintKeys;
import com.paintedvoid.client.ShapeTextures;
import net.minecraft.client.model.object.equipment.ShieldModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.special.ShieldSpecialRenderer;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemDisplayContext;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Shields are invisible until painted, then drawn in their real 3D shape with the painting. */
@Mixin(ShieldSpecialRenderer.class)
public class ShieldModelRendererMixin {
    @Shadow @Final private ShieldModel model;

    @Inject(method = "render(Lnet/minecraft/core/component/DataComponentMap;Lnet/minecraft/world/item/ItemDisplayContext;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;IIZ)V",
            at = @At("HEAD"), cancellable = true)
    private void paintedvoid$paintedShield(@Nullable DataComponentMap data, ItemDisplayContext ctx, PoseStack matrices,
                                           MultiBufferSource consumers, int light, int overlay, boolean glint, CallbackInfo ci) {
        ci.cancel();
        Identifier tex = ShapeTextures.full(PaintKeys.SHIELD);
        if (tex == null) return;
        matrices.pushPose();
        matrices.scale(1f, -1f, -1f);
        VertexConsumer vc = ItemRenderer.getFoilBuffer(consumers, RenderTypes.entityCutoutNoCull(tex),
                ctx == ItemDisplayContext.GUI, glint);
        model.handle().render(matrices, vc, light, overlay);
        model.plate().render(matrices, vc, light, overlay);
        matrices.popPose();
    }
}
