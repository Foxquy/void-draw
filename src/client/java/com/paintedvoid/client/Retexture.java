package com.paintedvoid.client;

import java.util.ArrayList;
import java.util.List;
import java.util.function.ToIntFunction;
import net.minecraft.client.model.geom.builders.UVPair;
import com.mojang.blaze3d.platform.Transparency;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.sprite.Material;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;

/**
 * Moves a quad's UVs from its vanilla sprite onto a painting sprite, and drops biome tinting.
 * Block paintings hold their faces in rows of three; the quad goes to the tile of its face.
 */
public final class Retexture {
        private Retexture() {}

    public static BakedQuad quad(BakedQuad q, TextureAtlasSprite to, int face, int faces) {
        TextureAtlasSprite from = q.materialInfo().sprite();
        float du = from.getU1() - from.getU0(), dv = from.getV1() - from.getV0();
        float tw = (to.getU1() - to.getU0()), th = (to.getV1() - to.getV0());
        float u0 = to.getU0(), v0 = to.getV0();
        if (faces > 1) {
            tw /= 3f;
            th /= faces / 3f;
            u0 += (face % 3) * tw;
            v0 += (face / 3) * th;
        }
        long[] uv = new long[4];
        for (int v = 0; v < 4; v++) {
            float u = UVPair.unpackU(q.packedUV(v)), w = UVPair.unpackV(q.packedUV(v));
            float fu = du == 0 ? 0 : (u - from.getU0()) / du;
            float fv = dv == 0 ? 0 : (w - from.getV0()) / dv;
            uv[v] = UVPair.pack(u0 + fu * tw, v0 + fv * th);
        }
        return new BakedQuad(q.position0(), q.position1(), q.position2(), q.position3(), uv[0], uv[1], uv[2], uv[3],
                q.direction(), material(q, to));
    }

    /** The settings of a painted quad: our sprite, no biome tint, clear pixels cut out. */
    static BakedQuad.MaterialInfo material(BakedQuad q, TextureAtlasSprite to) {
        BakedQuad.MaterialInfo old = q.materialInfo();
        Transparency transparency = old.layer() == ChunkSectionLayer.TRANSLUCENT ? Transparency.TRANSLUCENT : Transparency.TRANSPARENT;
        return BakedQuad.MaterialInfo.of(new Material.Baked(to, false), transparency, -1,
                old.shadeDirectionOverride(), old.lightEmission());
    }

    /**
     * For flat icons of two-part things, like doors: the top half of the picture shows the upper half's painting,
     * and the bottom half the lower one's. A quad that goes across the middle is cut in two there.
     */
    static List<BakedQuad> bothHalves(List<BakedQuad> in, TextureAtlasSprite to) {
        List<BakedQuad> out = new ArrayList<>();
        for (BakedQuad q : in) {
            TextureAtlasSprite from = q.materialInfo().sprite();
            float[] u = new float[4], v = new float[4]; // where each corner is on the picture, 0 to 1
            for (int i = 0; i < 4; i++) {
                u[i] = (UVPair.unpackU(q.packedUV(i)) - from.getU0()) / (from.getU1() - from.getU0());
                v[i] = (UVPair.unpackV(q.packedUV(i)) - from.getV0()) / (from.getV1() - from.getV0());
            }
            float middle = (v[0] + v[1] + v[2] + v[3]) / 4, top = Math.min(Math.min(v[0], v[1]), Math.min(v[2], v[3])), bottom = 2 * middle - top;
            for (int half = 0; half < 2; half++) {
                float start = half == 1 ? 0 : 0.5f; // where this half's part of the picture starts
                if (top < 0.499f && bottom > 0.501f || (middle < 0.5f) == (half == 1)) out.add(halfOf(q, to, u, v, start, half * 6 + q.direction().ordinal()));
            }
        }
        return out;
    }

    /** The part of a quad between start and start + 0.5 on the picture, stretched over a whole face of the painting. */
    private static BakedQuad halfOf(BakedQuad q, TextureAtlasSprite to, float[] u, float[] v, float start, int face) {
        Vector3fc[] p = new Vector3fc[4];
        long[] uv = new long[4];
        for (int i = 0; i < 4; i++) {
            float at = Math.clamp(v[i], start, start + 0.5f);
            // the corner straight above or below this one on the picture: move towards it to where the cut is
            int other = Math.abs(v[(i + 1) % 4] - v[i]) > Math.abs(v[(i + 3) % 4] - v[i]) ? (i + 1) % 4 : (i + 3) % 4;
            float t = at == v[i] ? 0 : (at - v[i]) / (v[other] - v[i]);
            p[i] = new Vector3f(q.position(i)).lerp(q.position(other), t);
            float tw = (to.getU1() - to.getU0()) / 3, th = (to.getV1() - to.getV0()) / 4;
            uv[i] = UVPair.pack(to.getU0() + (face % 3 + u[i]) * tw, to.getV0() + (face / 3 + (at - start) * 2) * th);
        }
        return new BakedQuad(p[0], p[1], p[2], p[3], uv[0], uv[1], uv[2], uv[3], q.direction(), material(q, to));
    }

    public static List<BakedQuad> quads(List<BakedQuad> in, TextureAtlasSprite to, int faces, ToIntFunction<BakedQuad> faceOf) {
        List<BakedQuad> out = new ArrayList<>(in.size());
        for (BakedQuad q : in) out.add(quad(q, to, faces > 1 ? faceOf.applyAsInt(q) : 0, faces));
        return out;
    }
}
