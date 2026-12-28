package com.paintedvoid.client;

import com.paintedvoid.PaintKeys;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.AtlasIds;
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
        TextureAtlasSprite s = Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(AtlasIds.BLOCKS)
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
            if (PaintKeys.halves(key) == 2) {
                // a bed's icon is both halves, one after the other; a sunflower's is only the flower; a door's is its own picture
                int half = halfOf(key, original);
                PaintedBlockModel model = half < 0 ? null : PaintedBlockModel.of(PaintKeys.withHalf(BuiltInRegistries.BLOCK.getValue(key).defaultBlockState(), half));
                if (model == null) return Retexture.bothHalves(original, s);
                return Retexture.quads(original, s, PaintKeys.faces(key), model::faceOf);
            }
            return Retexture.quads(original, s, PaintKeys.faces(key), q -> q.direction().ordinal());
        });
    }

    /** Which half of a two-part block these quads are from, going by the textures only that half has. -1 if it's neither. */
    private static int halfOf(Identifier key, List<BakedQuad> quads) {
        Set<Identifier> lower = textures(key, 0), upper = textures(key, 1);
        for (BakedQuad q : quads) {
            Identifier texture = q.materialInfo().sprite().contents().name();
            if (lower.contains(texture) != upper.contains(texture)) return upper.contains(texture) ? 1 : 0;
        }
        return -1;
    }

    private static Set<Identifier> textures(Identifier key, int half) {
        Set<Identifier> out = new HashSet<>();
        for (var part : PaintedBlockModel.defaultParts(key, half))
            for (BakedQuad q : PaintedBlockModel.allQuads(part)) out.add(q.materialInfo().sprite().contents().name());
        return out;
    }
}
