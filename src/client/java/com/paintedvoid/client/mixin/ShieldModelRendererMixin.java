package com.paintedvoid.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.paintedvoid.PaintKeys;
import com.paintedvoid.client.ShapeTextures;
import net.minecraft.client.model.object.equipment.ShieldModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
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

    @Inject(method = "submit(Lnet/minecraft/core/component/DataComponentMap;Lnet/minecraft/world/item/ItemDisplayContext;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;IIZI)V",
            at = @At("HEAD"), cancellable = true)
    private void paintedvoid$paintedShield(@Nullable DataComponentMap data, ItemDisplayContext ctx, PoseStack matrices,
                                           SubmitNodeCollector collector, int light, int overlay, boolean glint,
                                           int outline, CallbackInfo ci) {
        ci.cancel();
        Identifier tex = ShapeTextures.full(PaintKeys.SHIELD);
        if (tex == null) return;
        matrices.pushPose();
        matrices.scale(1f, -1f, -1f);
        RenderType type = RenderTypes.entityCutoutNoCull(tex);
        collector.submitModelPart(model.handle(), matrices, type, light, overlay, null, false, glint);
        collector.submitModelPart(model.plate(), matrices, type, light, overlay, null, false, glint);
        matrices.popPose();
    }
}
