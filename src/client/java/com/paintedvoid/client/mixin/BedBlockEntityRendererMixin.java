package com.paintedvoid.client.mixin;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.paintedvoid.client.ShapeTextures;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.function.Function;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.blockentity.BedRenderer;
import net.minecraft.client.resources.model.Material;
import net.minecraft.resources.Identifier;

/** Painted beds (placed and held) use their 3D painting instead of the vanilla bed texture. */
@Mixin(BedRenderer.class)
public class BedBlockEntityRendererMixin {
    @Redirect(method = "renderPiece", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/resources/model/Material;buffer(Lnet/minecraft/client/renderer/MultiBufferSource;Ljava/util/function/Function;)Lcom/mojang/blaze3d/vertex/VertexConsumer;"))
    private VertexConsumer paintedvoid$paintedBed(Material sprite, MultiBufferSource consumers,
                                                  Function<Identifier, RenderType> layer) {
        // sprite is e.g. minecraft:entity/bed/white -> key minecraft:white_bed
        Identifier tex = sprite.texture();
        String path = tex.getPath();
        if (path.startsWith("entity/bed/")) {
            Identifier painted = ShapeTextures.full(Identifier.fromNamespaceAndPath(tex.getNamespace(), path.substring("entity/bed/".length()) + "_bed"));
            if (painted != null) return consumers.getBuffer(RenderTypes.entityCutout(painted));
        }
        return sprite.buffer(consumers, layer);
    }
}
