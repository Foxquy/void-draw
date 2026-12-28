package com.paintedvoid.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.paintedvoid.PaintKeys;
import com.paintedvoid.client.ShapeModel.Face;
import com.paintedvoid.client.mixin.SpriteContentsAccessor;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.RedstoneWireBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.RedstoneSide;
import net.minecraft.world.level.block.state.properties.WallSide;

/**
 * Builds the 3D shape of a block from its real model, so what you paint on is what will stand in the world.
 * Every side shows the same part of the painting here as it does there (see PaintedBlockModel.faceOf).
 */
final class BlockShape {
    private static final int N = PaintKeys.SIZE;
    /** Same shading Minecraft uses on each side of a block, in Direction order. */
    private static final float[] SHADE = {0.5f, 1f, 0.8f, 0.8f, 0.6f, 0.6f};

    private final ShapeModel shape;
    private final int faces;
    /** Which pixels of the shape's "look" are filled in, and the first texture found on each face of the painting. */
    private final boolean[] looked;
    private final TextureAtlasSprite[] first;

    private BlockShape(Identifier key) {
        faces = PaintKeys.faces(key);
        shape = new ShapeModel(PaintKeys.imageWidth(key), PaintKeys.imageHeight(key), true, "Block");
        looked = new boolean[faces * PaintKeys.PIXELS];
        first = new TextureAtlasSprite[faces];
    }

    static ShapeModel of(Identifier key) {
        BlockShape b = new BlockShape(key);
        try {
            b.build(key);
        } catch (Exception e) {
            // another mod's model did something unexpected: fall back to a plain cube
            b.shape.faces.clear();
            b.shape.look = null;
        }
        if (b.shape.faces.isEmpty()) b.cube();
        return b.shape;
    }

    private void build(Identifier key) {
        BlockState state = BuiltInRegistries.BLOCK.getValue(key).defaultBlockState();
        List<BlockStateModelPart> normal = PaintedBlockModel.defaultParts(key);
        shape.seeThrough = SeeThrough.is(state, normal);
        state = joined(state);
        shape.look = new int[faces * PaintKeys.PIXELS];
        if (PaintKeys.halves(key) == 2) {
            // doors, beds and tall plants are two blocks: the head of a bed is in front of the foot, the rest goes upwards
            boolean bed = state.hasProperty(BlockStateProperties.BED_PART) && state.hasProperty(BlockStateProperties.HORIZONTAL_FACING);
            Direction to = bed ? state.getValue(BlockStateProperties.HORIZONTAL_FACING) : Direction.UP;
            // pitcher crops only have an upper half once they've grown
            if (state.hasProperty(BlockStateProperties.AGE_4)) state = state.setValue(BlockStateProperties.AGE_4, 4);
            add(PaintKeys.withHalf(state, 0), 0, 0, 0);
            add(PaintKeys.withHalf(state, 1), to.getStepX() * N, to.getStepY() * N, to.getStepZ() * N);
        } else {
            add(state, 0, 0, 0);
        }
        // parts of the painting that don't show on this shape get the rest of that face's texture
        TextureAtlasSprite spare = normal.isEmpty() ? null : normal.getFirst().particleMaterial().sprite();
        for (int i = 0; i < looked.length; i++) {
            TextureAtlasSprite s = first[i / PaintKeys.PIXELS] != null ? first[i / PaintKeys.PIXELS] : spare;
            if (!looked[i] && s != null) shape.look[i] = pixel(s, i % N, i % PaintKeys.PIXELS / N);
        }
        if (shape.faces.isEmpty() && spare == null) shape.look = null;
    }

    /** Fences, walls, panes and redstone are just a post or a dot on their own, so show them joined to something. */
    private static BlockState joined(BlockState s) {
        Block b = s.getBlock();
        if (b instanceof CrossCollisionBlock)
            return s.setValue(CrossCollisionBlock.EAST, true).setValue(CrossCollisionBlock.WEST, true);
        if (b instanceof WallBlock)
            return s.setValue(WallBlock.EAST, WallSide.LOW).setValue(WallBlock.WEST, WallSide.LOW);
        if (b instanceof RedstoneWireBlock)
            for (var side : RedstoneWireBlock.PROPERTY_BY_DIRECTION.values()) s = s.setValue(side, RedstoneSide.SIDE);
        return s;
    }

    private void add(BlockState state, float dx, float dy, float dz) {
        PaintedBlockModel model = PaintedBlockModel.of(state);
        if (model == null) return;
        for (BlockStateModelPart part : straight(model))
            for (BakedQuad q : PaintedBlockModel.allQuads(part)) add(q, model.faceOf(q), dx, dy, dz);
    }

    private void add(BakedQuad q, int tile, float dx, float dy, float dz) {
        float[][] p = new float[4][];
        for (int i = 0; i < 4; i++) p[i] = new float[]{q.position(i).x() * N + dx, q.position(i).y() * N + dy, q.position(i).z() * N + dz};
        float[] normal = ShapeModel.normal(p), t = texture(q);
        if (t[2] - t[0] < 0.01f || t[3] - t[1] < 0.01f || ShapeModel.dot(normal, normal) == 0) return;
        // Textures can be turned or flipped on a side. Matching corners to the texture's corners undoes that.
        float[][] c = new float[4][];
        for (int i = 0; i < 4; i++) {
            boolean left = u(q, i) - t[0] < t[2] - u(q, i), top = v(q, i) - t[1] < t[3] - v(q, i);
            c[top ? left ? 1 : 0 : left ? 2 : 3] = p[i];
        }
        for (float[] corner : c) if (corner == null) return;
        Direction light = q.materialInfo().shadeDirectionOverride();
        Face f = new Face(c, t[0] + PaintKeys.tileX(tile), t[1] + PaintKeys.tileY(tile), t[2] + PaintKeys.tileX(tile), t[3] + PaintKeys.tileY(tile),
                0, tile, SHADE[(light != null ? light : q.direction()).ordinal()], normal);
        TextureAtlasSprite s = q.materialInfo().sprite();
        // e.g. the tinted overlay on grass blocks lies right on top of the side under it, and shows the same pixels
        for (Face o : shape.faces) if (same(f, o)) return;
        shape.faces.add(f);
        if (first[tile] == null) first[tile] = s;
        for (int v = f.vMin; v < f.vMax; v++)
            for (int u = f.uMin; u < f.uMax; u++) {
                int i = shape.index(u, v);
                if (!looked[i]) shape.look[i] = pixel(s, u % N, v % N);
                looked[i] = true;
            }
    }

    private static boolean same(Face a, Face b) {
        if (a.tile != b.tile || ShapeModel.dot(a.normal, b.normal) < 0.99f) return false;
        if (Math.abs(a.u1 - b.u1) + Math.abs(a.v1 - b.v1) + Math.abs(a.u2 - b.u2) + Math.abs(a.v2 - b.v2) > 0.01f) return false;
        for (int c = 0; c < 4; c++)
            for (int i = 0; i < 3; i++) if (Math.abs(a.p[c][i] - b.p[c][i]) > 0.02f) return false;
        return true;
    }

    /** The plain full cube, for things without a block model (chests, heads, banners). */
    private void cube() {
        float n = N;
        float[][][] corners = { // top right, top left, bottom left, bottom right of each texture
                {{n, 0, n}, {0, 0, n}, {0, 0, 0}, {n, 0, 0}}, {{n, n, 0}, {0, n, 0}, {0, n, n}, {n, n, n}},
                {{0, n, 0}, {n, n, 0}, {n, 0, 0}, {0, 0, 0}}, {{n, n, n}, {0, n, n}, {0, 0, n}, {n, 0, n}},
                {{0, n, n}, {0, n, 0}, {0, 0, 0}, {0, 0, n}}, {{n, n, 0}, {n, n, n}, {n, 0, n}, {n, 0, 0}}};
        for (int f = 0; f < faces; f++) {
            int u = PaintKeys.tileX(f), v = PaintKeys.tileY(f), up = f / 6 * N; // an upper half goes on top
            float[][] c = new float[4][];
            for (int i = 0; i < 4; i++) c[i] = new float[]{corners[f % 6][i][0], corners[f % 6][i][1] + up, corners[f % 6][i][2]};
            shape.faces.add(new Face(c, u, v, u + N, v + N, 0, f, SHADE[f % 6], ShapeModel.normal(c)));
        }
        shape.seeThrough = false;
    }

    // ------------------------------------------------------------------ textures

    /** Where corner i of a quad is on its own texture, 0 to 16 across. */
    private static float u(BakedQuad q, int i) {
        TextureAtlasSprite s = q.materialInfo().sprite();
        return (UVPair.unpackU(q.packedUV(i)) - s.getU0()) / (s.getU1() - s.getU0()) * N;
    }

    private static float v(BakedQuad q, int i) {
        TextureAtlasSprite s = q.materialInfo().sprite();
        return (UVPair.unpackV(q.packedUV(i)) - s.getV0()) / (s.getV1() - s.getV0()) * N;
    }

    /** The part of its texture a quad shows: left, top, right, bottom. */
    private static float[] texture(BakedQuad q) {
        float[] t = {N, N, 0, 0};
        for (int i = 0; i < 4; i++) {
            t[0] = Math.min(t[0], u(q, i));
            t[1] = Math.min(t[1], v(q, i));
            t[2] = Math.max(t[2], u(q, i));
            t[3] = Math.max(t[3], v(q, i));
        }
        return t;
    }

    private static int pixel(TextureAtlasSprite s, int x, int y) {
        NativeImage img = ((SpriteContentsAccessor) s.contents()).paintedvoid$getImage();
        return img.getPixel(x * s.contents().width() / N, y * s.contents().height() / N);
    }

    /**
     * Grass, stone, sand and so on are turned round at random in the world. Out of those versions, this picks
     * the one that's the same way round as the flat canvas.
     */
    private static List<BlockStateModelPart> straight(PaintedBlockModel model) {
        List<BlockStateModelPart> best = List.of();
        int most = -1;
        for (int seed = 42; seed < 42 + 64; seed++) {
            List<BlockStateModelPart> parts = model.normalParts(seed);
            int n = 0;
            for (BlockStateModelPart part : parts)
                for (BakedQuad q : PaintedBlockModel.allQuads(part)) if (isStraight(q)) n++;
            if (n > most) { most = n; best = parts; }
        }
        return best;
    }

    /** Whether a quad has its texture the way round Minecraft puts it on a plain cube. */
    private static boolean isStraight(BakedQuad q) {
        for (int i = 0; i < 4; i++) {
            float x = q.position(i).x() * N, y = q.position(i).y() * N, z = q.position(i).z() * N;
            float u = switch (q.direction()) {
                case NORTH -> N - x;
                case WEST -> z;
                case EAST -> N - z;
                default -> x;
            };
            float v = switch (q.direction()) {
                case DOWN -> N - z;
                case UP -> z;
                default -> N - y;
            };
            if (Math.abs(u - u(q, i)) + Math.abs(v - v(q, i)) > 0.1f) return false;
        }
        return true;
    }

    // ------------------------------------------------------------------ what you can't see on the shape

    /**
     * Some of a painting is out of reach in 3D, but does show when the block is placed another way (the top half of
     * a double slab, an open trapdoor, stairs facing the other way) or on its icon. If that stayed empty, there would
     * be holes in the block later on. So whatever is still empty there is copied from the part most like it.
     */
    static void fillHidden(Identifier key, ShapeModel shape, int[] pixels) {
        try {
            boolean[] open = ShapeView.reachable(shape), needed = everSeen(key), todo = new boolean[pixels.length];
            boolean solidIcon = hasSolidIcon(BuiltInRegistries.BLOCK.getValue(key));
            for (int i = 0; i < todo.length; i++) todo[i] = !open[i] && (needed[i] || solidIcon) && (pixels[i] >>> 24) == 0;
            for (int f = 0; f < pixels.length / PaintKeys.PIXELS; f++) {
                // the way of copying that covers the most, again and again until there's nothing left to copy
                for (int way = bestCopy(f, pixels, open, todo); way >= 0; way = bestCopy(f, pixels, open, todo))
                    for (int i = 0; i < PaintKeys.PIXELS; i++) {
                        int to = f * PaintKeys.PIXELS + i, from = copyFrom(f, i, way);
                        if (!todo[to] || !open[from]) continue;
                        pixels[to] = pixels[from];
                        todo[to] = false;
                    }
            }
            for (int i = 0; i < todo.length; i++) if (todo[i]) stretch(i, pixels, open);
        } catch (Exception e) {
            // another mod's block did something unexpected; then those pixels just stay empty
        }
    }

    /** Where pixel i of face f could be copied from: the same face mirrored (0 to 2), or the same spot on another face. */
    private static int copyFrom(int f, int i, int way) {
        int x = i % N, y = i / N;
        return switch (way) {
            case 0 -> f * PaintKeys.PIXELS + y * N + N - 1 - x;
            case 1 -> f * PaintKeys.PIXELS + (N - 1 - y) * N + x;
            case 2 -> f * PaintKeys.PIXELS + (N - 1 - y) * N + N - 1 - x;
            case 3 -> (f ^ 1) * PaintKeys.PIXELS + i; // the opposite face
            case 10 -> (f + 6) % 12 * PaintKeys.PIXELS + i; // the other half of a door, bed or tall plant
            default -> (f / 6 * 6 + way - 4) * PaintKeys.PIXELS + i;
        };
    }

    /** The way that covers most of what's still to do; if they're equal, the same face, then the face with the most paint. */
    private static int bestCopy(int f, int[] pixels, boolean[] open, boolean[] todo) {
        int best = -1, most = 0;
        for (int way = 0; way < (pixels.length > 6 * PaintKeys.PIXELS ? 11 : 10); way++) {
            int covered = 0, painted = 0;
            for (int i = 0; i < PaintKeys.PIXELS; i++) {
                int from = copyFrom(f, i, way);
                if (!todo[f * PaintKeys.PIXELS + i] || !open[from]) continue;
                covered++;
                if (way < 3 || (pixels[from] >>> 24) != 0) painted++;
            }
            int score = covered * 1000 + painted;
            if (covered > 0 && score > most) { most = score; best = way; }
        }
        return best;
    }

    /** Copies the nearest pixel you can reach, on the same face if possible. */
    private static void stretch(int to, int[] pixels, boolean[] open) {
        int best = to, nearest = Integer.MAX_VALUE;
        for (int from = 0; from < pixels.length; from++) {
            int dx = from % N - to % N, dy = from % PaintKeys.PIXELS / N - to % PaintKeys.PIXELS / N;
            int d = dx * dx + dy * dy + (from / PaintKeys.PIXELS == to / PaintKeys.PIXELS ? 0 : 1000);
            if (open[from] && d < nearest) { nearest = d; best = from; }
        }
        pixels[to] = pixels[best];
    }

    /** Whether the block's icon is a small 3D block, which can show any part of the painting. Torches and doors have a flat one. */
    private static boolean hasSolidIcon(Block block) {
        Minecraft mc = Minecraft.getInstance();
        ItemStackRenderState icon = new ItemStackRenderState();
        mc.getItemModelResolver().updateForTopItem(icon, new ItemStack(block), ItemDisplayContext.GUI, mc.level, null, 0);
        return icon.usesBlockLight();
    }

    /** Which pixels of the painting can show on the block at all, whichever way it's placed or joined up. */
    static boolean[] everSeen(Identifier key) {
        boolean[] seen = new boolean[PaintKeys.pixels(key)];
        boolean any = false;
        List<Set<Object>> doneByHalf = List.of(Collections.newSetFromMap(new IdentityHashMap<>()), Collections.newSetFromMap(new IdentityHashMap<>()));
        try {
            for (Block b : BuiltInRegistries.BLOCK) {
                if (!PaintKeys.of(b).equals(key)) continue; // torches on walls share the painting of the ones on the floor
                for (BlockState s : b.getStateDefinition().getPossibleStates()) {
                    PaintedBlockModel m = PaintedBlockModel.of(s);
                    Set<Object> done = doneByHalf.get(PaintKeys.half(s));
                    if (m == null || !done.add(m.wrapped())) continue;
                    List<BlockStateModelPart> parts = new ArrayList<>();
                    for (int seed = 0; seed < 16; seed++) parts.addAll(m.normalParts(seed)); // all the random versions
                    for (BlockStateModelPart part : parts) {
                        if (!done.add(part)) continue;
                        for (BakedQuad q : PaintedBlockModel.allQuads(part)) {
                            float[] t = texture(q);
                            int face = m.faceOf(q);
                            for (int y = (int) (t[1] + 0.01f); y < t[3] - 0.01f; y++)
                                for (int x = (int) (t[0] + 0.01f); x < t[2] - 0.01f; x++) seen[face * PaintKeys.PIXELS + y * N + x] = any = true;
                        }
                    }
                }
            }
        } catch (Exception e) {
            any = false;
        }
        if (!any) Arrays.fill(seen, true);
        return seen;
    }
}
