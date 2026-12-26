package com.paintedvoid.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.paintedvoid.client.ShapeTextures;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BedRenderer;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.Material;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Painted beds (placed and held) use their 3D painting instead of the vanilla bed texture. */
@Mixin(BedRenderer.class)
public class BedBlockEntityRendererMixin {
    @Redirect(method = "submitPiece", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/SubmitNodeCollector;submitModel(Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/rendertype/RenderType;IIILnet/minecraft/client/renderer/texture/TextureAtlasSprite;ILnet/minecraft/client/renderer/feature/ModelFeatureRenderer$CrumblingOverlay;)V"))
    private void paintedvoid$paintedBed(SubmitNodeCollector collector, Model<Object> model, Object modelState,
                                        PoseStack pose, RenderType type, int light, int overlay, int color,
                                        TextureAtlasSprite atlasSprite, int outline,
                                        ModelFeatureRenderer.CrumblingOverlay crumbling,
                                        // the arguments of submitPiece itself
                                        PoseStack matrices, SubmitNodeCollector queue, Model.Simple piece,
                                        Direction direction, Material material) {
        // material is e.g. minecraft:entity/bed/white -> key minecraft:white_bed
        Identifier tex = material.texture();
        String path = tex.getPath();
        if (path.startsWith("entity/bed/")) {
            Identifier painted = ShapeTextures.full(Identifier.fromNamespaceAndPath(tex.getNamespace(), path.substring("entity/bed/".length()) + "_bed"));
            if (painted != null) {
                // a whole texture of our own, so no atlas sprite
                collector.submitModel(model, modelState, pose, RenderTypes.entityCutout(painted), light, overlay, color,
                        null, outline, crumbling);
                return;
            }
        }
        collector.submitModel(model, modelState, pose, type, light, overlay, color, atlasSprite, outline, crumbling);
    }
}
