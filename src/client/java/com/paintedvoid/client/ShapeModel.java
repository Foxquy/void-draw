package com.paintedvoid.client;

import com.paintedvoid.PaintKeys;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.resources.Identifier;

/**
 * A 3D shape you can paint on: the flat sides it's made of, and which part of the painting each side shows.
 * Armour and the shield are built here, from the same boxes Minecraft uses. Blocks come from {@link BlockShape}.
 *
 * Positions are in model units (1 = one pixel), with y up. Armour faces +z.
 */
public final class ShapeModel {
    /** One flat side: corners p0..p3 carry texture coords (u2,v1) (u1,v1) (u1,v2) (u2,v2). */
    public static final class Face {
        public final float[][] p;
        public final float u1, v1, u2, v2;
        /** The pixels of the painting on this side: uMin to uMax - 1 across, vMin to vMax - 1 down. */
        public final int uMin, uMax, vMin, vMax;
        /** Armour: which piece this belongs to (see the tabs). */
        public final int piece;
        /** Blocks: which of the painting's six faces this shows, in Direction order. */
        public final int tile;
        public final float shade;
        /** Points straight out of this side, so you can tell which way it faces. */
        public final float[] normal;

        Face(float[][] p, float u1, float v1, float u2, float v2, int piece, int tile, float shade, float[] normal) {
            this.p = p; this.u1 = u1; this.v1 = v1; this.u2 = u2; this.v2 = v2;
            this.piece = piece; this.tile = tile; this.shade = shade; this.normal = normal;
            // some models (signs, shelves) end partway through a pixel; that pixel still counts as theirs
            uMin = (int) Math.floor(Math.min(u1, u2) + 0.01f);
            uMax = Math.max(uMin + 1, (int) Math.ceil(Math.max(u1, u2) - 0.01f));
            vMin = (int) Math.floor(Math.min(v1, v2) + 0.01f);
            vMax = Math.max(vMin + 1, (int) Math.ceil(Math.max(v1, v2) - 0.01f));
        }

        /** Whether the painting's pixel (u, v) is on this side. */
        public boolean has(int u, int v) {
            return u >= uMin && u < uMax && v >= vMin && v < vMax;
        }

        /** The point on this side at texture position (u, v). */
        public float[] at(float u, float v) {
            float a = (u - u1) / (u2 - u1), b = (v - v1) / (v2 - v1);
            float[] o = new float[3];
            for (int i = 0; i < 3; i++) o[i] = p[1][i] + a * (p[0][i] - p[1][i]) + b * (p[2][i] - p[1][i]);
            return o;
        }

        /** Whether the painting runs straight on from this side to the other, as if they were one flat side. */
        private boolean joins(Face o) {
            if (tile != o.tile || piece != o.piece) return false;
            // the same three points of the painting have to land on the same three places
            for (float[] t : new float[][]{{u1, v1}, {u1 + 16, v1}, {u1, v1 + 16}}) {
                float[] a = at(t[0], t[1]), b = o.at(t[0], t[1]);
                for (int i = 0; i < 3; i++) if (Math.abs(a[i] - b[i]) > 0.05f) return false;
            }
            return true;
        }
    }

    public final int texW, texH;
    /** Piece names for the tabs ("All" is added by the painter); a single piece means no tabs. */
    public final String[] pieces;
    public final List<Face> faces = new ArrayList<>();
    /** Blocks: the painting is six 16x16 faces in a 3x2 grid, stored one face after the other. */
    public final boolean block;
    /** Whether you can see through the pixels that aren't painted (armour, leaves, glass, flowers). */
    boolean seeThrough = true;
    /** Blocks: what it normally looks like, laid out like the painting (for tracing). Null if unknown. */
    int[] look;
    private DrawOrder order;

    ShapeModel(int texW, int texH, boolean block, String... pieces) {
        this.texW = texW;
        this.texH = texH;
        this.block = block;
        this.pieces = pieces;
    }

    /** The shape to paint this on, or null if it's flat (items and liquids). */
    public static ShapeModel of(Identifier key) {
        if (PaintKeys.isArmorKey(key)) return armor();
        if (PaintKeys.SHIELD.equals(key)) return shield();
        return PaintKeys.faces(key) > 1 ? BlockShape.of(key) : null;
    }

    public static final int HELMET = 0, CHEST = 1, LEGS = 2, BOOTS = 3;

    /**
     * Armour as worn: the top half of the texture is the outer layer (helmet, chestplate, boots),
     * the bottom half the leggings, same as the two vanilla armour sheets stacked.
     */
    private static ShapeModel armor() {
        ShapeModel m = new ShapeModel(64, 64, false, "Helmet", "Chest", "Legs", "Boots");
        float outer = 1f, inner = 0.5f;
        m.box(HELMET, 0, 0, -4, -8, -4, 8, 8, 8, outer, 0, 0, 0, false);
        m.box(CHEST, 16, 16, -4, 0, -2, 8, 12, 4, outer, 0, 0, 0, false);
        m.box(CHEST, 40, 16, -3, -2, -2, 4, 12, 4, outer, -5, 2, 0, false);
        m.box(CHEST, 40, 16, -1, -2, -2, 4, 12, 4, outer, 5, 2, 0, true);
        m.box(LEGS, 16, 48, -4, 0, -2, 8, 12, 4, inner, 0, 0, 0, false);
        m.box(LEGS, 0, 48, -2, 0, -2, 4, 12, 4, inner - 0.1f, -1.9f, 12, 0, false);
        m.box(LEGS, 0, 48, -2, 0, -2, 4, 12, 4, inner - 0.1f, 1.9f, 12, 0, true);
        m.box(BOOTS, 0, 16, -2, 0, -2, 4, 12, 4, outer - 0.1f, -1.9f, 12, 0, false);
        m.box(BOOTS, 0, 16, -2, 0, -2, 4, 12, 4, outer - 0.1f, 1.9f, 12, 0, true);
        return m;
    }

    private static ShapeModel shield() {
        ShapeModel m = new ShapeModel(64, 64, false, "Shield");
        m.box(0, 0, 0, -6, -11, -2, 12, 22, 1, 0, 0, 0, 0, false);
        m.box(0, 26, 0, -1, -3, -1, 2, 6, 6, 0, 0, 0, 0, false);
        return m;
    }

    /** Same corners and texture layout as Minecraft's ModelPart.Cuboid. */
    private void box(int piece, int u, int v, float x, float y, float z, float w, float h, float d,
                     float dil, float px, float py, float pz, boolean mirror) {
        float x1 = x - dil + px, y1 = y - dil + py, z1 = z - dil + pz;
        float x2 = x + w + dil + px, y2 = y + h + dil + py, z2 = z + d + dil + pz;
        if (mirror) { float t = x2; x2 = x1; x1 = t; }
        float[] a = disp(x1, y1, z1), b = disp(x2, y1, z1), c = disp(x2, y2, z1), e = disp(x1, y2, z1);
        float[] f = disp(x1, y1, z2), g = disp(x2, y1, z2), hh = disp(x2, y2, z2), i = disp(x1, y2, z2);
        float[] mid = disp((x1 + x2) / 2, (y1 + y2) / 2, (z1 + z2) / 2);
        float j = u, k = u + d, l = u + d + w, mm = u + d + w + w, n = u + d + w + d, o = u + d + w + d + w;
        float p = v, q = v + d, r = v + d + h;
        // model y points down, so the model's "down" side is the top in the world
        side(new float[][]{g, f, a, b}, k, p, l, q, piece, 1f, mid);      // top
        side(new float[][]{c, e, i, hh}, l, q, mm, p, piece, 0.5f, mid);  // bottom
        side(new float[][]{a, f, i, e}, j, q, k, r, piece, 0.6f, mid);    // right side
        side(new float[][]{b, a, e, c}, k, q, l, r, piece, 0.8f, mid);    // front
        side(new float[][]{g, b, c, hh}, l, q, n, r, piece, 0.6f, mid);   // left side
        side(new float[][]{f, g, hh, i}, n, q, o, r, piece, 0.8f, mid);   // back
    }

    /** One side of a box. A mirrored box has its corners the other way round, so make sure it points outwards. */
    private void side(float[][] p, float u1, float v1, float u2, float v2, int piece, float shade, float[] mid) {
        float[] n = normal(p);
        float out = 0;
        for (int i = 0; i < 3; i++) out += ((p[0][i] + p[2][i]) / 2 - mid[i]) * n[i];
        if (out < 0) for (int i = 0; i < 3; i++) n[i] = -n[i];
        faces.add(new Face(p, u1, v1, u2, v2, piece, 0, shade, n));
    }

    /** Model space (y down, front at -z) -> display space (y up, front at +z). */
    private static float[] disp(float x, float y, float z) {
        return new float[]{x, -y, -z};
    }

    /** Points straight out of a flat shape, on the side where its corners go round anticlockwise. */
    static float[] normal(float[][] p) {
        float ax = p[1][0] - p[0][0], ay = p[1][1] - p[0][1], az = p[1][2] - p[0][2];
        float bx = p[2][0] - p[1][0], by = p[2][1] - p[1][1], bz = p[2][2] - p[1][2];
        float nx = ay * bz - az * by, ny = az * bx - ax * bz, nz = ax * by - ay * bx;
        float len = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        return len < 1e-6f ? new float[3] : new float[]{nx / len, ny / len, nz / len};
    }

    static float dot(float[] a, float[] b) {
        return a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
    }

    // ------------------------------------------------------------------ the painting on the shape

    /** Where the painting's pixel (u, v) is in the painter's list of pixels. */
    public int index(int u, int v) {
        if (!block) return v * texW + u;
        int face = v / PaintKeys.SIZE * 3 + u / PaintKeys.SIZE;
        return face * PaintKeys.PIXELS + v % PaintKeys.SIZE * PaintKeys.SIZE + u % PaintKeys.SIZE;
    }

    /**
     * The side pixel (u, v) is on, if you can get there from f without going round a corner: f itself, or one
     * that carries straight on from it (the side of some stairs is really two). Null if f's surface ends before that.
     */
    public Face beside(Face f, int u, int v) {
        if (f.has(u, v)) return f;
        for (Face g : faces) if (g.has(u, v) && f.joins(g)) return g;
        return null;
    }

    /** The same place on the opposite half: of the whole face for blocks, of just this side for armour. */
    public int mirror(Face f, int u) {
        int from = block ? u - u % PaintKeys.SIZE : f.uMin, to = block ? from + PaintKeys.SIZE : f.uMax;
        return from + to - 1 - u;
    }

    /** Pixels of the painting used by the given piece (or every piece for -1). */
    public boolean[] used(int piece) {
        boolean[] out = new boolean[texW * texH];
        for (Face f : faces) {
            if (piece >= 0 && f.piece != piece) continue;
            for (int v = f.vMin; v < f.vMax; v++)
                for (int u = f.uMin; u < f.uMax; u++) out[index(u, v)] = true;
        }
        return out;
    }

    /** Works out what's in front of what the first time it's needed. */
    DrawOrder order() {
        if (order == null) order = DrawOrder.of(this);
        return order;
    }
}
