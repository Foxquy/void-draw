package com.paintedvoid.client;

import com.paintedvoid.PaintKeys;
import net.minecraft.client.model.geom.builders.UVPair;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;

/**
 * Flat items (tools, ingots, food...) in Minecraft are a 1-pixel-thick slab: a front, a back,
 * and little side walls around every opaque pixel. Those walls come from the normal texture, so
 * for a painting they're rebuilt here from the painted pixels.
 */
public final class ItemThickness {
    private ItemThickness() {}

    private static final float Z0 = 7.5f / 16f, Z1 = 8.5f / 16f;

    /** @return the painted item with thickness, or null if this isn't a normal flat item model */
    public static List<BakedQuad> build(List<BakedQuad> original, TextureAtlasSprite paint, int[] px) {
        BakedQuad front = null, back = null;
        for (BakedQuad q : original) {
            float[] b = bounds(q);
            if (b[2] < Z0 - 0.01f || b[5] > Z1 + 0.01f) return null; // something sticks out: not a flat item
            boolean full = b[0] < 0.01f && b[3] > 0.99f && b[1] < 0.01f && b[4] > 0.99f;
            if (full && q.direction() == Direction.SOUTH && front == null) front = q;
            if (full && q.direction() == Direction.NORTH && back == null) back = q;
        }
        if (front == null || back == null) return null;

        List<BakedQuad> out = new ArrayList<>();
        BakedQuad.MaterialInfo material = Retexture.material(front, paint);
        out.add(Retexture.quad(front, paint, 0, 1));
        out.add(Retexture.quad(back, paint, 0, 1));
        int n = PaintKeys.SIZE;
        for (int y = 0; y < n; y++)
            for (int x = 0; x < n; x++) {
                if (clear(px, x, y)) continue;
                float x0 = x / 16f, x1 = (x + 1) / 16f, yt = 1 - y / 16f, yb = 1 - (y + 1) / 16f;
                if (clear(px, x, y - 1)) wall(out, material, x, y, x0, yt, Z0, x1, yt, Z0, x1, yt, Z1, x0, yt, Z1);
                if (clear(px, x, y + 1)) wall(out, material, x, y, x0, yb, Z0, x0, yb, Z1, x1, yb, Z1, x1, yb, Z0);
                if (clear(px, x - 1, y)) wall(out, material, x, y, x0, yb, Z0, x0, yt, Z0, x0, yt, Z1, x0, yb, Z1);
                if (clear(px, x + 1, y)) wall(out, material, x, y, x1, yb, Z0, x1, yb, Z1, x1, yt, Z1, x1, yt, Z0);
            }
        return out;
    }

    private static boolean clear(int[] px, int x, int y) {
        int n = PaintKeys.SIZE;
        return x < 0 || y < 0 || x >= n || y >= n || (px[y * n + x] >>> 24) == 0;
    }

    /** One side wall, coloured like its pixel. Added both ways round so it shows from either side. */
    private static void wall(List<BakedQuad> out, BakedQuad.MaterialInfo material, int px, int py, float... v) {
        TextureAtlasSprite s = material.sprite();
        float u = s.getU((px + 0.5f) / 16f), w = s.getV((py + 0.5f) / 16f);
        for (int pass = 0; pass < 2; pass++) {
            Vector3f[] p = new Vector3f[4];
            for (int i = 0; i < 4; i++) {
                int k = pass == 0 ? i : 3 - i;
                p[i] = new Vector3f(v[k * 3], v[k * 3 + 1], v[k * 3 + 2]);
            }
            long uv = UVPair.pack(u, w);
            Vector3f a = new Vector3f(p[1]).sub(p[0]);
            Vector3f b = new Vector3f(p[2]).sub(p[0]);
            Vector3f nrm = a.cross(b);
            Direction face = Direction.getApproximateNearest(nrm.x, nrm.y, nrm.z);
            out.add(new BakedQuad(p[0], p[1], p[2], p[3], uv, uv, uv, uv, face, material));
        }
    }

    private static float[] bounds(BakedQuad q) {
        float[] b = {9, 9, 9, -9, -9, -9};
        for (int i = 0; i < 4; i++)
            for (int c = 0; c < 3; c++) {
                float f = q.position(i).get(c);
                b[c] = Math.min(b[c], f);
                b[c + 3] = Math.max(b[c + 3], f);
            }
        return b;
    }
}
