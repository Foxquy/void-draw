package com.paintedvoid.client;

import java.util.ArrayList;
import java.util.List;
import java.util.function.ToIntFunction;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;

/**
 * Moves a quad's UVs from its vanilla sprite onto a painting sprite, and drops biome tinting.
 * Block paintings hold six faces in a 3x2 grid; the quad goes to the tile of its face.
 */
public final class Retexture {
    private static final int STRIDE = 8, UV = 4;

    private Retexture() {}

    public static BakedQuad quad(BakedQuad q, TextureAtlasSprite to, int face, int faces) {
        TextureAtlasSprite from = q.sprite();
        int[] data = q.vertices().clone();
        float du = from.getU1() - from.getU0(), dv = from.getV1() - from.getV0();
        float tw = (to.getU1() - to.getU0()), th = (to.getV1() - to.getV0());
        float u0 = to.getU0(), v0 = to.getV0();
        if (faces > 1) {
            tw /= 3f;
            th /= 2f;
            u0 += (face % 3) * tw;
            v0 += (face / 3) * th;
        }
        for (int v = 0; v < 4; v++) {
            int i = v * STRIDE + UV;
            float u = Float.intBitsToFloat(data[i]), w = Float.intBitsToFloat(data[i + 1]);
            float fu = du == 0 ? 0 : (u - from.getU0()) / du;
            float fv = dv == 0 ? 0 : (w - from.getV0()) / dv;
            data[i] = Float.floatToRawIntBits(u0 + fu * tw);
            data[i + 1] = Float.floatToRawIntBits(v0 + fv * th);
        }
        return new BakedQuad(data, -1, q.direction(), to, q.shade(), q.lightEmission());
    }

    public static List<BakedQuad> quads(List<BakedQuad> in, TextureAtlasSprite to, int faces, ToIntFunction<BakedQuad> faceOf) {
        List<BakedQuad> out = new ArrayList<>(in.size());
        for (BakedQuad q : in) out.add(quad(q, to, faces > 1 ? faceOf.applyAsInt(q) : 0, faces));
        return out;
    }
}
