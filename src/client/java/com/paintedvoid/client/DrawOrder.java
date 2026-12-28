package com.paintedvoid.client;

import com.paintedvoid.client.ShapeModel.Face;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Menus have no depth: whatever is drawn last ends up on top. So a 3D shape has to be drawn from back to front.
 *
 * This sorts a shape once, in a way that works from every angle. It takes one side and splits the rest into
 * "in front of it" and "behind it", cutting any that stick through. Then it does the same with each of those two
 * groups, and so on. (That's a "BSP tree", the trick the first Doom used to draw its levels.)
 */
final class DrawOrder {
    /** What's across an edge of a piece, when it isn't another pixel: the surface ends there, or it was cut there. */
    static final int ENDS = -1, CUT = -2;

    /**
     * One pixel of the painting, where it is on the shape (or part of one, if it had to be cut).
     * @param index which pixel of the painting
     * @param p     its corners in 3D
     * @param next  for the edge after each corner: the painting's pixel across it, ENDS or CUT
     */
    record Piece(Face side, int index, boolean even, float[][] p, int[] next) {}

    /** A side, or what's left of it after cutting: its outline, in (u, v) on the painting. */
    private record Cutting(Face side, List<float[]> outline) {}

    private static final float CLOSE = 0.01f;

    private final Face plane;
    private final List<Piece> pieces = new ArrayList<>();
    private DrawOrder behind, front;

    static DrawOrder of(ShapeModel shape) {
        List<Cutting> all = new ArrayList<>();
        for (Face f : shape.faces) {
            float l = Math.min(f.u1, f.u2), r = Math.max(f.u1, f.u2), t = Math.min(f.v1, f.v2), b = Math.max(f.v1, f.v2);
            all.add(new Cutting(f, List.of(new float[]{l, t}, new float[]{r, t}, new float[]{r, b}, new float[]{l, b})));
        }
        return new DrawOrder(shape, all);
    }

    private DrawOrder(ShapeModel shape, List<Cutting> parts) {
        plane = bestSplit(parts);
        List<Cutting> before = new ArrayList<>(), after = new ArrayList<>();
        for (Cutting c : parts) {
            float[] line = height(c.side, plane);
            float lo = 0, hi = 0;
            for (float[] t : c.outline) {
                float h = line[0] * t[0] + line[1] * t[1] + line[2];
                lo = Math.min(lo, h);
                hi = Math.max(hi, h);
            }
            if (lo > -CLOSE && hi < CLOSE) addPieces(shape, c);
            else if (lo > -CLOSE) after.add(c);
            else if (hi < CLOSE) before.add(c);
            else {
                after.add(new Cutting(c.side, cut(c.outline, line[0], line[1], line[2])));
                before.add(new Cutting(c.side, cut(c.outline, -line[0], -line[1], -line[2])));
            }
        }
        if (!before.isEmpty()) behind = new DrawOrder(shape, before);
        if (!after.isEmpty()) front = new DrawOrder(shape, after);
    }

    /** Goes through every piece, furthest first. @param towards points from the shape towards you */
    void backToFront(float[] towards, Consumer<Piece> draw) {
        boolean facing = ShapeModel.dot(plane.normal, towards) > 0;
        DrawOrder far = facing ? behind : front, near = facing ? front : behind;
        if (far != null) far.backToFront(towards, draw);
        pieces.forEach(draw);
        if (near != null) near.backToFront(towards, draw);
    }

    /** The side that cuts through the fewest others, and leaves about as many in front as behind. */
    private static Face bestSplit(List<Cutting> parts) {
        Face best = null;
        int bestCost = Integer.MAX_VALUE;
        int step = Math.max(1, parts.size() / 40); // no need to try them all on very detailed shapes
        for (int i = 0; i < parts.size(); i += step) {
            Face f = parts.get(i).side;
            int cuts = 0, balance = 0;
            for (Cutting c : parts) {
                float[] line = height(c.side, f);
                boolean over = false, under = false;
                for (float[] t : c.outline) {
                    float h = line[0] * t[0] + line[1] * t[1] + line[2];
                    over |= h >= CLOSE;
                    under |= h <= -CLOSE;
                }
                if (over && under) cuts++;
                else balance += over ? 1 : under ? -1 : 0;
            }
            int cost = cuts * 4 + Math.abs(balance);
            if (cost < bestCost) { bestCost = cost; best = f; }
        }
        return best;
    }

    /** How far the spot (u, v) on side f is in front of the plane, as {a, b, c}: a * u + b * v + c. */
    private static float[] height(Face f, Face plane) {
        float[] o = f.at(0, 0), u = f.at(1, 0), v = f.at(0, 1), n = plane.normal;
        float c = ShapeModel.dot(n, o);
        return new float[]{ShapeModel.dot(n, u) - c, ShapeModel.dot(n, v) - c, c - ShapeModel.dot(n, plane.p[0])};
    }

    /** The part of a flat outline where a * u + b * v + c is above zero. */
    private static List<float[]> cut(List<float[]> outline, float a, float b, float c) {
        List<float[]> out = new ArrayList<>();
        for (int i = 0; i < outline.size(); i++) {
            float[] p = outline.get(i), q = outline.get((i + 1) % outline.size());
            float hp = a * p[0] + b * p[1] + c, hq = a * q[0] + b * q[1] + c;
            if (hp >= 0) out.add(p);
            if (hp > 0 && hq < 0 || hp < 0 && hq > 0) {
                float t = hp / (hp - hq);
                out.add(new float[]{p[0] + t * (q[0] - p[0]), p[1] + t * (q[1] - p[1])});
            }
        }
        return out;
    }

    private static float area(List<float[]> outline) {
        float sum = 0;
        for (int i = 0; i < outline.size(); i++) {
            float[] p = outline.get(i), q = outline.get((i + 1) % outline.size());
            sum += p[0] * q[1] - q[0] * p[1];
        }
        return Math.abs(sum) / 2;
    }

    /** Cuts what's left of a side up into the painting's pixels. */
    private void addPieces(ShapeModel shape, Cutting c) {
        Face f = c.side;
        float left = Math.min(f.u1, f.u2), right = Math.max(f.u1, f.u2), top = Math.min(f.v1, f.v2), bottom = Math.max(f.v1, f.v2);
        for (int v = f.vMin; v < f.vMax; v++)
            for (int u = f.uMin; u < f.uMax; u++) {
                float l = Math.max(u, left), r = Math.min(u + 1, right), t = Math.max(v, top), b = Math.min(v + 1, bottom);
                List<float[]> o = cut(cut(cut(cut(c.outline, 1, 0, -l), -1, 0, r), 0, 1, -t), 0, -1, b);
                if (o.size() < 3 || area(o) < 0.001f) continue;
                float[][] p = new float[o.size()][];
                int[] next = new int[o.size()];
                for (int i = 0; i < p.length; i++) {
                    float[] from = o.get(i), to = o.get((i + 1) % p.length);
                    p[i] = f.at(from[0], from[1]);
                    next[i] = both(from[1], to[1], t) ? across(shape, f, u, v - 1)
                            : both(from[0], to[0], r) ? across(shape, f, u + 1, v)
                            : both(from[1], to[1], b) ? across(shape, f, u, v + 1)
                            : both(from[0], to[0], l) ? across(shape, f, u - 1, v) : CUT;
                }
                pieces.add(new Piece(f, shape.index(u, v), (u + v) % 2 == 0, p, next));
            }
    }

    private static boolean both(float a, float b, float at) {
        return Math.abs(a - at) < 0.001f && Math.abs(b - at) < 0.001f;
    }

    private static int across(ShapeModel shape, Face f, int u, int v) {
        return shape.beside(f, u, v) == null ? ENDS : shape.index(u, v);
    }
}
