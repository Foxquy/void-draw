package com.paintedvoid.client.mixin;

import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(TextureAtlasSprite.class)
public interface TextureAtlasSpriteAccessor {
    /** Width of the border the atlas keeps round this sprite, in pixels. */
    @Accessor("padding")
    int paintedvoid$getPadding();
}
