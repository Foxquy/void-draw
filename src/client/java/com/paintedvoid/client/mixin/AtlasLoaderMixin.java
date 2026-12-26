package com.paintedvoid.client.mixin;

import com.mojang.blaze3d.platform.NativeImage;
import com.paintedvoid.PaintKeys;
import com.paintedvoid.client.ClientPaints;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.atlas.SpriteResourceLoader;
import net.minecraft.client.renderer.texture.atlas.SpriteSourceList;
import net.minecraft.client.resources.metadata.animation.FrameSize;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceMetadata;

/** Adds one blank sprite per paintable thing to the block atlas (blocks: a 3x2 grid of faces). */
@Mixin(SpriteSourceList.class)
public class AtlasLoaderMixin {
    @Unique private boolean paintedvoid$blocks;

    @Inject(method = "load", at = @At("RETURN"))
    private static void paintedvoid$tag(ResourceManager rm, ResourceLocation id, CallbackInfoReturnable<SpriteSourceList> cir) {
        if (id.getNamespace().equals("minecraft") && id.getPath().equals("blocks")) {
            ((AtlasLoaderMixin) (Object) cir.getReturnValue()).paintedvoid$blocks = true;
        }
    }

    @Inject(method = "list", at = @At("RETURN"), cancellable = true)
    private void paintedvoid$addPaintSprites(ResourceManager rm, CallbackInfoReturnable<List<Function<SpriteResourceLoader, SpriteContents>>> cir) {
        if (!paintedvoid$blocks) return;
        List<Function<SpriteResourceLoader, SpriteContents>> list = new ArrayList<>(cir.getReturnValue());
        for (ResourceLocation key : PaintKeys.allKeys()) {
            if (PaintKeys.isShapeKey(key)) continue; // drawn with their own texture (see ShapeTextures)
            ResourceLocation spriteId = PaintKeys.spriteId(key);
            list.add(opener -> {
                int w = PaintKeys.imageWidth(key), h = PaintKeys.imageHeight(key);
                NativeImage img = new NativeImage(w, h, true);
                ClientPaints.fillImage(key, img);
                return new SpriteContents(spriteId, new FrameSize(w, h), img, ResourceMetadata.EMPTY);
            });
        }
        cir.setReturnValue(list);
    }
}
