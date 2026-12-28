package com.paintedvoid.client;

import com.paintedvoid.client.DrawOrder.Piece;
import com.paintedvoid.client.ShapeModel.Face;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * A 3D view of a shape on the screen: where it is, which way it's turned and how close you are.
 * Draws the painting on the shape, and tells which of its pixels is under the mouse.
 */
final class ShapeView {
    /** A spot on the painting, and the side of the shape it's on (null on the flat canvas). */
    record Spot(Face side, float u, float v) {}

    private static final float MAX_ZOOM = 12;
    static final int PLAIN_EDGE = 0x70FFFFFF;
    /** Turning to look straight at each face of a block, in Direction order. That's the same way up as the flat canvas. */
    private static final float[][] STRAIGHT_AT = {{0, -90}, {0, 90}, {180, 0}, {0, 0}, {90, 0}, {-90, 0}};

    private final ShapeModel shape;
    float yaw, pitch;
    private int x, y, width, height;
    private int piece = -1; // armour piece being shown (-1 = all)
    private float zoom = 1;
    /** The middle of what's shown, and the point the view turns around (the same one until you zoom in). */
    private float[] middle, target;
    /** How far the shape reaches from its middle: sideways, and in any direction. */
    private float wide, far;

    // where the screen's right, up and "towards you" point in 3D, and how big a model unit is on screen
    private float[] right, up, towards;
    private float scale;

    ShapeView(ShapeModel shape, float yaw, float pitch) {
        this.shape = shape;
        this.yaw = yaw;
        this.pitch = pitch;
        show(-1);
    }

    void place(int x, int y, int width, int height) {
        this.x = x; this.y = y; this.width = width; this.height = height;
    }

    boolean contains(double mx, double my) {
        return mx >= x && mx < x + width && my >= y && my < y + height;
    }

    private boolean shows(Face f) {
        return piece < 0 || f.piece == piece;
    }

    /** Shows one piece of armour (or everything for -1), filling the view whichever way it's turned. */
    void show(int piece) {
        this.piece = piece;
        float[] lo = {1e9f, 1e9f, 1e9f}, hi = {-1e9f, -1e9f, -1e9f};
        for (Face f : shape.faces) {
            if (!shows(f)) continue;
            for (float[] c : f.p) for (int i = 0; i < 3; i++) { lo[i] = Math.min(lo[i], c[i]); hi[i] = Math.max(hi[i], c[i]); }
        }
        middle = new float[]{(lo[0] + hi[0]) / 2, (lo[1] + hi[1]) / 2, (lo[2] + hi[2]) / 2};
        wide = far = 1;
        for (Face f : shape.faces) {
            if (!shows(f)) continue;
            for (float[] c : f.p) {
                float dx = c[0] - middle[0], dy = c[1] - middle[1], dz = c[2] - middle[2];
                wide = Math.max(wide, (float) Math.sqrt(dx * dx + dz * dz));
                far = Math.max(far, (float) Math.sqrt(dx * dx + dy * dy + dz * dz));
            }
        }
        resetZoom();
    }

    // ------------------------------------------------------------------ turning and zooming

    /** Has to be called before using the fields it sets, since turning or zooming changes them. */
    private void aim() {
        double ry = Math.toRadians(yaw), rp = Math.toRadians(pitch);
        float cy = (float) Math.cos(ry), sy = (float) Math.sin(ry), cp = (float) Math.cos(rp), sp = (float) Math.sin(rp);
        right = new float[]{cy, 0, sy};
        up = new float[]{sy * sp, cp, -cy * sp};
        towards = new float[]{-sy * cp, sp, cy * cp};
        scale = Math.min(width / wide, height / far) * 0.47f * zoom;
    }

    void resetZoom() {
        zoom = 1;
        target = middle.clone();
    }

    /** Turns it by a mouse movement. Zoomed in it turns slower, so it keeps up with the mouse. */
    void spin(double dx, double dy, float speed) {
        turn((float) dx * speed / zoom, (float) dy * speed / zoom);
    }

    void turn(float yaw, float pitch) {
        this.yaw += yaw;
        this.pitch = Math.clamp(this.pitch + pitch, -90f, 90f);
    }

    void turnRound() {
        lookFromBehind(this);
        resetZoom();
    }

    /** Turns to the opposite side of what another view shows. For blocks that's the underside too. */
    void lookFromBehind(ShapeView other) {
        yaw = other.yaw + 180;
        pitch = shape.block ? -other.pitch : other.pitch;
    }

    /** Turns to look straight at one face of a block. */
    void faceStraight(int tile) {
        yaw = STRAIGHT_AT[tile % 6][0];
        pitch = STRAIGHT_AT[tile % 6][1];
        resetZoom();
    }

    /** Zooms in or out, keeping whatever is under the mouse where it is. */
    void zoom(double mx, double my, double steps) {
        Spot under = pick(mx, my);
        aim();
        float before = scale;
        zoom = (float) Math.clamp(zoom * Math.pow(1.25, steps), 1, MAX_ZOOM);
        aim();
        float slide = 1 / before - 1 / scale, limit = far * (1 - 1 / zoom);
        float[] off = {target[0] - middle[0], target[1] - middle[1], target[2] - middle[2]};
        float a = ShapeModel.dot(off, right) + (float) (mx - x - width / 2.0) * slide;
        float b = ShapeModel.dot(off, up) - (float) (my - y - height / 2.0) * slide;
        float c = ShapeModel.dot(off, towards);
        if (under != null) { // turn around the surface you're looking at, not the middle of the block
            float[] p = under.side.at(under.u, under.v);
            c = ShapeModel.dot(new float[]{p[0] - middle[0], p[1] - middle[1], p[2] - middle[2]}, towards);
        }
        // don't wander off the shape; all the way out, everything is back in the middle
        float length = (float) Math.sqrt(a * a + b * b), keep = length > limit ? limit / length : 1;
        for (int i = 0; i < 3; i++)
            target[i] = middle[i] + (a * right[i] + b * up[i]) * keep + Math.clamp(c, -limit, limit) * towards[i];
    }

    // ------------------------------------------------------------------ picking

    private float screenX(float[] p) {
        return x + width / 2f + ((p[0] - target[0]) * right[0] + (p[2] - target[2]) * right[2]) * scale;
    }

    private float screenY(float[] p) {
        return y + height / 2f - ((p[0] - target[0]) * up[0] + (p[1] - target[1]) * up[1] + (p[2] - target[2]) * up[2]) * scale;
    }

    /** The spot on the shape under the mouse, or null. */
    Spot pick(double mx, double my) {
        if (!contains(mx, my)) return null;
        aim();
        Spot best = null;
        double nearest = -1e9;
        for (Face f : shape.faces) {
            if (!shows(f) || ShapeModel.dot(f.normal, towards) < 0.01f) continue; // turned away from you
            // where the mouse is between this side's corners: a along the top (0 to 1), b down the side
            float x1 = screenX(f.p[1]), y1 = screenY(f.p[1]);
            double ax = screenX(f.p[0]) - x1, ay = screenY(f.p[0]) - y1, bx = screenX(f.p[2]) - x1, by = screenY(f.p[2]) - y1;
            double det = ax * by - ay * bx, dx = mx - x1, dy = my - y1;
            if (Math.abs(det) < 1e-9) continue;
            double a = (dx * by - dy * bx) / det, b = (ax * dy - ay * dx) / det;
            if (a < 0 || a > 1 || b < 0 || b > 1) continue;
            float d1 = ShapeModel.dot(f.p[1], towards);
            double depth = d1 + a * (ShapeModel.dot(f.p[0], towards) - d1) + b * (ShapeModel.dot(f.p[2], towards) - d1);
            if (depth < nearest - 0.001) continue;
            nearest = depth;
            best = new Spot(f, Math.clamp((float) (f.u1 + a * (f.u2 - f.u1)), f.uMin, f.uMax - 0.001f),
                    Math.clamp((float) (f.v1 + b * (f.v2 - f.v1)), f.vMin, f.vMax - 0.001f));
        }
        return best;
    }

    /** Which pixels of the painting you can click on from some angle. Anything else is always covered up. */
    static boolean[] reachable(ShapeModel shape) {
        boolean[] out = new boolean[shape.texW * shape.texH];
        ShapeView v = new ShapeView(shape, 0, 0);
        v.place(0, 0, 1000, 1000);
        for (int pitch = -90; pitch <= 90; pitch += 30)
            for (int yaw = 0; yaw < 360; yaw += 45) {
                v.yaw = yaw;
                v.pitch = pitch;
                v.aim();
                shape.order().backToFront(v.towards, p -> {
                    if (out[p.index()] || ShapeModel.dot(p.side().normal, v.towards) < 0.01f) return;
                    float x = 0, y = 0;
                    for (float[] c : p.p()) { x += v.screenX(c) / p.p().length; y += v.screenY(c) / p.p().length; }
                    Spot s = v.pick(x, y);
                    if (s != null) out[shape.index((int) s.u, (int) s.v)] = true;
                });
            }
        return out;
    }

    // ------------------------------------------------------------------ drawing

    private static int shade(int argb, float s) {
        int r = (int) (((argb >> 16) & 255) * s), g = (int) (((argb >> 8) & 255) * s), b = (int) ((argb & 255) * s);
        return (argb & 0xFF000000) | (r << 16) | (g << 8) | b;
    }

    /**
     * Draws the painting on the shape.
     * @param look  what to show faintly where nothing is painted yet (for tracing), or null
     * @param lit   pixels to light up everywhere they show, or null
     * @param edges outline colour for each of a block's faces, or null for plain outlines
     */
    void draw(GuiGraphicsExtractor ctx, int[] pixels, int[] look, boolean[] lit, int[] edges) {
        aim();
        GuiQuads out = new GuiQuads(ctx, x, y, width, height);
        shape.order().backToFront(towards, p -> draw(out, p, pixels, look, lit, edges));
        out.submit(ctx);
    }

    private void draw(GuiQuads out, Piece p, int[] pixels, int[] look, boolean[] lit, int[] edges) {
        Face f = p.side();
        if (!shows(f)) return;
        boolean front = ShapeModel.dot(f.normal, towards) > 0.001f;
        // the world never shows the insides of blocks; just hint at the far edges if you can see through it
        if (!front && shape.block && !shape.seeThrough) return;

        int n = p.p().length;
        float[] sx = new float[n], sy = new float[n];
        float left = 1e9f, top = 1e9f, right = -1e9f, bottom = -1e9f;
        for (int i = 0; i < n; i++) {
            sx[i] = screenX(p.p()[i]);
            sy[i] = screenY(p.p()[i]);
            left = Math.min(left, sx[i]);
            top = Math.min(top, sy[i]);
            right = Math.max(right, sx[i]);
            bottom = Math.max(bottom, sy[i]);
        }
        if (right < x || left > x + width || bottom < y || top > y + height) return; // outside the view

        if (front || !shape.block) {
            int px = pixels[p.index()], ghost = look == null ? 0 : look[p.index()];
            if ((px >>> 24) != 0) {
                fill(out, sx, sy, shade(px | 0xFF000000, f.shade));
            } else {
                // not painted: a checkerboard, see-through if that's how it will look in the world
                boolean traced = (ghost >>> 24) != 0;
                if (shape.seeThrough) { if (front) fill(out, sx, sy, p.even() ? 0x20FFFFFF : 0x14FFFFFF); }
                else if (traced) fill(out, sx, sy, shade(p.even() ? 0xFF8C8C8C : 0xFF787878, f.shade)); // fainter, so it doesn't drown out the texture
                else fill(out, sx, sy, shade(p.even() ? 0xFF9A9A9A : 0xFF6E6E6E, f.shade));
                if (traced) fill(out, sx, sy, (shade(ghost, f.shade) & 0xFFFFFF) | 0x90000000);
            }
        }
        int edge = !front ? 0x30FFFFFF : edges != null ? edges[f.tile] : PLAIN_EDGE;
        boolean glow = front && lit != null && lit[p.index()];
        if (glow) fill(out, sx, sy, 0x50FFFF40);
        for (int i = 0; i < n; i++) {
            int next = p.next()[i];
            if (glow && next != DrawOrder.CUT && (next < 0 || !lit[next])) rim(out, sx, sy, i, 1.5f, 0xFFFFFF00); // where the lit area ends
            else if (next == DrawOrder.ENDS && (front || shape.block)) rim(out, sx, sy, i, edge == PLAIN_EDGE ? 0.6f : 1f, edge);
            else if (next >= 0 && front && scale >= 8) rim(out, sx, sy, i, 0.5f, 0x22000000); // a grid, once there's room for it
        }
    }

    private static void fill(GuiQuads out, float[] sx, float[] sy, int color) {
        // a fan of four-sided shapes; an odd corner at the end makes a triangle
        for (int i = 1; i + 1 < sx.length; i += 2) {
            int last = Math.min(i + 2, sx.length - 1);
            out.quad(sx[0], sy[0], sx[i], sy[i], sx[i + 1], sy[i + 1], sx[last], sy[last], color);
        }
    }

    /**
     * A line along edge i of a pixel. It's drawn just inside the edge: that way it's hidden exactly where the
     * pixel is, and never sticks out over whatever is next to it.
     */
    private static void rim(GuiQuads out, float[] sx, float[] sy, int i, float width, int color) {
        int n = sx.length, j = (i + 1) % n, before = (i + n - 1) % n, after = (j + 1) % n;
        float dx = sx[j] - sx[i], dy = sy[j] - sy[i], len = (float) Math.sqrt(dx * dx + dy * dy);
        if (len < 0.01f) return;
        // go in along the pixel's other two edges, as far as the line is wide (but never past the middle)
        float a = Math.min(0.45f, width / Math.abs((dx * (sy[before] - sy[i]) - dy * (sx[before] - sx[i])) / len));
        float b = Math.min(0.45f, width / Math.abs((dx * (sy[after] - sy[j]) - dy * (sx[after] - sx[j])) / len));
        out.quad(sx[i], sy[i], sx[j], sy[j],
                sx[j] + (sx[after] - sx[j]) * b, sy[j] + (sy[after] - sy[j]) * b,
                sx[i] + (sx[before] - sx[i]) * a, sy[i] + (sy[before] - sy[i]) * a, color);
    }

    /**
     * Turns a block so you see as much of it as you can: the front corner, unless another corner shows more
     * (like the steps of some stairs).
     */
    void faceBest() {
        float best = 215;
        int most = 0;
        place(0, 0, 48, 48);
        for (float angle : new float[]{215, 145, 35, -35}) {
            yaw = angle;
            boolean[] seen = new boolean[shape.texW * shape.texH];
            int n = 0;
            for (int py = 0; py < 48; py++)
                for (int px = 0; px < 48; px++) {
                    Spot s = pick(px + 0.5, py + 0.5);
                    if (s == null) continue;
                    int i = shape.index((int) s.u, (int) s.v);
                    if (!seen[i]) n++;
                    seen[i] = true;
                }
            if (n > most + 8) { most = n; best = angle; } // a few pixels more or less doesn't matter
        }
        yaw = best;
    }
}
