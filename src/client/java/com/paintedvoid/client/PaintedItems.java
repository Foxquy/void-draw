package com.paintedvoid.client;

import com.paintedvoid.PaintKeys;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;

public final class PaintedItems {
    // Item models are rendered on the render thread only, so a plain map + sync is plenty.
    private static final Map<List<BakedQuad>, Map<Item, List<BakedQuad>>> CACHE = new IdentityHashMap<>();

    private PaintedItems() {}

    public static synchronized void clearCache() {
        CACHE.clear();
    }

    public static TextureAtlasSprite sprite(Identifier key) {
        TextureAtlasSprite s = ((TextureAtlas) Minecraft.getInstance().getTextureManager().getTexture(TextureAtlas.LOCATION_BLOCKS))
                .getSprite(PaintKeys.spriteId(key));
        return s.contents().name().equals(PaintKeys.spriteId(key)) ? s : null;
    }

    /** @return quads to draw for this item, or null to draw nothing */
    public static synchronized List<BakedQuad> quadsFor(Item item, List<BakedQuad> original) {
        if (!PaintFlag.painted(item)) return null;
        return CACHE.computeIfAbsent(original, k -> new IdentityHashMap<>()).computeIfAbsent(item, i -> {
            Identifier key = PaintKeys.of(i);
            TextureAtlasSprite s = key == null ? null : sprite(key);
            if (s == null) return original;
            int[] px = ClientPaints.get(key);
            if (px != null && PaintKeys.faces(key) == 1) {
                List<BakedQuad> thick = ItemThickness.build(original, s, px);
                if (thick != null) return thick;
            }
            return Retexture.quads(original, s, PaintKeys.faces(key), q -> q.direction().ordinal());
        });
    }
}
