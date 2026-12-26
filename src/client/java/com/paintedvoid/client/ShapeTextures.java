package com.paintedvoid.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.paintedvoid.PaintKeys;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

/**
 * Textures for things painted in 3D (worn armour, shields). The painting already is the texture, laid
 * out the way the game's model reads it, so it's used as-is: armour's top half is the outer layer
 * (helmet, chestplate, boots) and its bottom half the leggings.
 */
public final class ShapeTextures {
    private ShapeTextures() {}

    private static final Map<String, ResourceLocation> TEXTURES = new HashMap<>();

    /** Worn-armour texture for this key, or null if it isn't painted. */
    public static ResourceLocation armor(ResourceLocation key, boolean leggings) {
        return region(key, leggings ? 32 : 0, 32);
    }

    /** The whole 64x64 painting as a texture, or null if it isn't painted. */
    public static ResourceLocation full(ResourceLocation key) {
        return region(key, 0, 64);
    }

    private static synchronized ResourceLocation region(ResourceLocation key, int v0, int h) {
        int[] px = ClientPaints.get(key);
        if (px == null || px.length != PaintKeys.MAX_PIXELS) return null;
        return TEXTURES.computeIfAbsent(key + "#" + v0 + "x" + h, k -> {
            NativeImage img = new NativeImage(64, h, true);
            for (int y = 0; y < h; y++)
                for (int x = 0; x < 64; x++) img.setPixel(x, y, px[(v0 + y) * 64 + x]);
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath("paintedvoid", "shape/" + key.getNamespace() + "/" + key.getPath() + "_" + v0);
            Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(id::toString, img));
            return id;
        });
    }

    public static synchronized void clear() {
        var tm = Minecraft.getInstance().getTextureManager();
        for (ResourceLocation id : TEXTURES.values()) tm.release(id);
        TEXTURES.clear();
    }
}
