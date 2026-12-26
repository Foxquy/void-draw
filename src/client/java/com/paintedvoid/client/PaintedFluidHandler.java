package com.paintedvoid.client;

import com.paintedvoid.PaintKeys;
import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderHandler;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.material.FluidState;
import org.jetbrains.annotations.Nullable;

/** Painted water/lava use the painting for the still, flowing and overlay textures. */
public final class PaintedFluidHandler implements FluidRenderHandler {
    private final ResourceLocation key;
    private final TextureAtlasSprite[] sprites = new TextureAtlasSprite[3];

    public PaintedFluidHandler(ResourceLocation key) {
        this.key = key;
    }

    @Override
    public TextureAtlasSprite[] getFluidSprites(@Nullable BlockAndTintGetter view, @Nullable BlockPos pos, FluidState state) {
        return sprites;
    }

    @Override
    public void reloadTextures(TextureAtlas atlas) {
        TextureAtlasSprite s = atlas.getSprite(PaintKeys.spriteId(key));
        sprites[0] = s;
        sprites[1] = s;
        sprites[2] = s;
    }
}
