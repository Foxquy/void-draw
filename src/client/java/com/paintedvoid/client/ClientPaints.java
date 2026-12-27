package com.paintedvoid.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.Transparency;
import com.mojang.blaze3d.systems.RenderSystem;
import com.paintedvoid.PaintKeys;
import com.paintedvoid.client.mixin.SpriteContentsAccessor;
import com.paintedvoid.client.mixin.TextureAtlasSpriteAccessor;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.MipmapGenerator;
import net.minecraft.client.renderer.texture.MipmapStrategy;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.AtlasIds;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

/** Client copy of every painting, plus the bits that push them onto the GPU. */
public final class ClientPaints {
    private static final Map<Identifier, int[]> PAINTS = new ConcurrentHashMap<>();
    private static final Map<Identifier, String> PAINTERS = new ConcurrentHashMap<>();
    private static Map<Identifier, List<Object>> owners; // key -> blocks/items using it
    private static volatile boolean chunksDirty;
    public static volatile int atlasMipLevel = 4;

    private ClientPaints() {}

    private static Map<Identifier, List<Object>> owners() {
        if (owners == null) {
            Map<Identifier, List<Object>> m = new HashMap<>();
            for (Block b : BuiltInRegistries.BLOCK) m.computeIfAbsent(PaintKeys.of(b), k -> new ArrayList<>()).add(b);
            for (Item i : BuiltInRegistries.ITEM) {
                Identifier k = PaintKeys.of(i);
                if (k != null) m.computeIfAbsent(k, x -> new ArrayList<>()).add(i);
            }
            owners = m;
        }
        return owners;
    }

    public static int[] get(Identifier key) { return PAINTS.get(key); }
    public static String painter(Identifier key) { return PAINTERS.get(key); }
    public static int count() { return PAINTS.size(); }

    /** Called on the render thread when the server tells us about a painting. */
    public static void accept(Identifier key, int[] pixels, String painter) {
        if (pixels.length != PaintKeys.pixels(key)) return;
        PAINTS.put(key, pixels);
        if (!painter.isEmpty()) PAINTERS.put(key, painter);
        upload(key, pixels);
        for (Object o : owners().getOrDefault(key, List.of())) ((PaintFlag) o).paintedvoid$setPainted(true);
        chunksDirty = true;
    }

    /** Leaving a world: forget everything, the void returns. */
    public static void clear() {
        ShapeTextures.clear();
        PAINTS.clear();
        PAINTERS.clear();
        for (Block b : BuiltInRegistries.BLOCK) ((PaintFlag) b).paintedvoid$setPainted(false);
        for (Item i : BuiltInRegistries.ITEM) ((PaintFlag) i).paintedvoid$setPainted(false);
        chunksDirty = true;
    }

    private static int ticks;

    public static void tick(Minecraft client) {
        ticks++;
        animateLiquids(client);
        if (chunksDirty && client.levelExtractor != null) {
            chunksDirty = false;
            if (client.level != null) client.levelExtractor.allChanged();
        }
    }

    /** Ticks per pixel of movement: water drifts gently, lava oozes slower. */
    private static final int WATER_SPEED = 5, LAVA_SPEED = 12;

    /** Painted water and lava slowly slide along, a pixel at a time, looping every 16 pixels. */
    private static void animateLiquids(Minecraft client) {
        if (client.level == null || client.isPaused()) return;
        for (Identifier key : PAINTS.keySet()) {
            if (!PaintKeys.isLiquid(key)) continue;
            int speed = key.getPath().contains("lava") ? LAVA_SPEED : WATER_SPEED;
            if (ticks % speed != 0) continue;
            int shift = (ticks / speed) % PaintKeys.imageHeight(key);
            upload(key, shift);
        }
    }

    /** Fill a freshly created atlas image for this key (used when the atlas is (re)built). */
    public static void fillImage(Identifier key, NativeImage img) {
        fillImage(key, img, 0);
    }

    /** Same, with the picture moved down by {@code shift} pixels (wrapping round), for liquids. */
    private static void fillImage(Identifier key, NativeImage img, int shift) {
        int[] px = PAINTS.get(key);
        int w = PaintKeys.imageWidth(key), h = PaintKeys.imageHeight(key);
        int[] image = px == null ? null : PaintKeys.toImage(key, px);
        for (int y = 0; y < h; y++) {
            int sy = Math.floorMod(y - shift, h);
            for (int x = 0; x < w; x++)
                img.setPixel(x, y, image == null ? 0 : image[sy * w + x]);
        }
    }

    /** Write new pixels straight into the block atlas on the GPU. */
    private static void upload(Identifier key, int[] pixels) {
        upload(key, 0);
    }

    private static void upload(Identifier key, int shift) {
        Minecraft mc = Minecraft.getInstance();
        TextureAtlas atlas = mc.getAtlasManager().getAtlasOrThrow(AtlasIds.BLOCKS);
        TextureAtlasSprite sprite = atlas.getSprite(PaintKeys.spriteId(key));
        if (sprite == null || !sprite.contents().name().equals(PaintKeys.spriteId(key))) return;
        SpriteContentsAccessor acc = (SpriteContentsAccessor) sprite.contents();
        NativeImage base = acc.paintedvoid$getImage();
        fillImage(key, base, shift);
        NativeImage[] old = acc.paintedvoid$getMipmaps();
        NativeImage[] levels = MipmapGenerator.generateMipLevels(
                sprite.contents().name(), new NativeImage[]{base}, atlasMipLevel, MipmapStrategy.MEAN, 0f, Transparency.TRANSPARENT);
        for (int i = 1; i < old.length; i++) if (old[i] != base) old[i].close();
        acc.paintedvoid$setMipmaps(levels);
        for (int level = 0; level < levels.length; level++) write(atlas, sprite, levels[level], level);
    }

    /**
     * Copy one mip level to the sprite's place in the atlas. The atlas leaves a border round every sprite,
     * filled with the sprite's own edge pixels so neighbours don't bleed in, so that is filled in too.
     */
    private static void write(TextureAtlas atlas, TextureAtlasSprite sprite, NativeImage img, int level) {
        int border = ((TextureAtlasSpriteAccessor) sprite).paintedvoid$getPadding() >> level;
        int w = img.getWidth(), h = img.getHeight();
        try (NativeImage out = new NativeImage(w + 2 * border, h + 2 * border, false)) {
            for (int y = 0; y < out.getHeight(); y++)
                for (int x = 0; x < out.getWidth(); x++)
                    out.setPixel(x, y, img.getPixel(Math.clamp(x - border, 0, w - 1), Math.clamp(y - border, 0, h - 1)));
            out.writeToGpuTexture(RenderSystem.getDevice().createCommandEncoder(), atlas.getTexture().texture(),
                    level, 0, sprite.getX() >> level, sprite.getY() >> level);
        }
    }
}
