package com.paintedvoid.client.mixin;

import com.paintedvoid.client.ClientPaints;
import com.paintedvoid.client.PaintedItems;
import net.minecraft.client.renderer.texture.SpriteLoader;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TextureAtlas.class)
public class SpriteAtlasTextureMixin {
    @Shadow @Final private ResourceLocation location;

    @Inject(method = "upload", at = @At("RETURN"))
    private void paintedvoid$afterUpload(SpriteLoader.Preparations result, CallbackInfo ci) {
        if (location.equals(TextureAtlas.LOCATION_BLOCKS)) {
            ClientPaints.atlasMipLevel = result.mipLevel();
            PaintedItems.clearCache();
        }
    }
}
