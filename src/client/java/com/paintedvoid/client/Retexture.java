package com.paintedvoid.client;

import java.util.ArrayList;
import java.util.List;
import java.util.function.ToIntFunction;
import net.minecraft.client.model.geom.builders.UVPair;
import com.mojang.blaze3d.platform.Transparency;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;

/**
 * Moves a quad's UVs from its vanilla sprite onto a painting sprite, and drops biome tinting.
 * Block paintings hold six faces in a 3x2 grid; the quad goes to the tile of its face.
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
            th /= 2f;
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

    public static List<BakedQuad> quads(List<BakedQuad> in, TextureAtlasSprite to, int faces, ToIntFunction<BakedQuad> faceOf) {
        List<BakedQuad> out = new ArrayList<>(in.size());
        for (BakedQuad q : in) out.add(quad(q, to, faces > 1 ? faceOf.applyAsInt(q) : 0, faces));
        return out;
    }
}
