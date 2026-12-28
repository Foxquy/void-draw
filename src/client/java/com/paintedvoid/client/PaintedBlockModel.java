package com.paintedvoid.client;

import com.paintedvoid.PaintKeys;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadTransform;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import java.util.function.Predicate;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Wraps every block model: a clear block keeps its normal shape (drawn as sky, see SkyBlocks); once painted it renders the
 * original shape with each face using its own painted face.
 */
public final class PaintedBlockModel implements BlockStateModel {
    private final BlockStateModel wrapped;
    private final Block block;
    private final Identifier key;
    private final int faces;
    /** Doors, beds and tall plants: which half this is. */
    private final int half;
    private final TextureAtlasSprite paint;
    private final Map<BlockStateModelPart, BlockStateModelPart> parts = new ConcurrentHashMap<>();
    private volatile Map<TextureAtlasSprite, EnumSet<Direction>> defaultFaces;

    public PaintedBlockModel(BlockStateModel wrapped, BlockState state, TextureAtlasSprite paint) {
        this.wrapped = wrapped;
        this.block = state.getBlock();
        this.key = PaintKeys.of(block);
        this.faces = PaintKeys.faces(key);
        this.half = PaintKeys.halves(key) == 2 ? PaintKeys.half(state) : 0;
        this.paint = paint;
    }

    public BlockStateModel wrapped() { return wrapped; }

    /** The unpainted model of the block's default state, e.g. an upright log or a north-facing furnace. */
    public static List<BlockStateModelPart> defaultParts(Identifier key) {
        return defaultParts(key, PaintKeys.half(BuiltInRegistries.BLOCK.getValue(key).defaultBlockState()));
    }

    /** The same, for one half of a door, bed or tall plant. */
    static List<BlockStateModelPart> defaultParts(Identifier key, int half) {
        BlockState state = PaintKeys.withHalf(BuiltInRegistries.BLOCK.getValue(key).defaultBlockState(), half);
        BlockStateModel m = Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(state);
        if (m instanceof PaintedBlockModel pm) m = pm.wrapped;
        List<BlockStateModelPart> out = new ArrayList<>();
        m.collectParts(RandomSource.create(42L), out);
        return out;
    }

    /** The model of one block state, or null if another mod swapped it for something else. */
    static @Nullable PaintedBlockModel of(BlockState state) {
        return Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(state) instanceof PaintedBlockModel m ? m : null;
    }

    /** The unpainted model. Some blocks have a few versions that are picked at random; the seed picks one. */
    List<BlockStateModelPart> normalParts(long seed) {
        List<BlockStateModelPart> out = new ArrayList<>();
        wrapped.collectParts(RandomSource.create(seed), out);
        return out;
    }

    static List<BakedQuad> allQuads(BlockStateModelPart p) {
        List<BakedQuad> out = new ArrayList<>(p.getQuads(null));
        for (Direction d : Direction.values()) out.addAll(p.getQuads(d));
        return out;
    }

    /** Which faces each vanilla texture sits on in the default state (of this half). */
    private Map<TextureAtlasSprite, EnumSet<Direction>> defaultFaces() {
        Map<TextureAtlasSprite, EnumSet<Direction>> m = defaultFaces;
        if (m == null) {
            m = new HashMap<>();
            try {
                for (BlockStateModelPart p : defaultParts(key, half))
                    for (BakedQuad q : allQuads(p))
                        m.computeIfAbsent(q.materialInfo().sprite(), s -> EnumSet.noneOf(Direction.class)).add(q.direction());
            } catch (Exception ignored) {}
            defaultFaces = m;
        }
        return m;
    }

    /**
     * Picks the painted face for a quad. Faces follow the block: a log lying on its side shows
     * its painted top on the end, and a furnace's painted front turns with the furnace.
     */
    int faceOf(BakedQuad q) {
        return half * 6 + sideOf(q);
    }

    private int sideOf(BakedQuad q) {
        Direction d = q.direction();
        EnumSet<Direction> set = defaultFaces().get(q.materialInfo().sprite());
        if (set == null || set.isEmpty() || set.contains(d)) return d.ordinal();
        for (Direction o : set) if (o.getAxisDirection() == d.getAxisDirection()) return o.ordinal();
        return set.iterator().next().ordinal();
    }

    @Override
    public void collectParts(RandomSource random, List<BlockStateModelPart> out) {
        if (!PaintFlag.painted(block)) {
            // Clear block: keep its normal shape. It's drawn in the "solid" layer, which only blocks
            // the view (see SkyBlocks), so you see the sky through it and nothing behind it.
            wrapped.collectParts(random, out);
            return;
        }
        int start = out.size();
        wrapped.collectParts(random, out);
        for (int i = start; i < out.size(); i++) {
            out.set(i, parts.computeIfAbsent(out.get(i), Part::new));
        }
    }

    /**
     * In the world, a painted block is drawn twice: its normal shape in the "solid" layer, which only
     * blocks the view like a clear block does (see SkyBlocks), and its painting on top. So pixels left
     * clear show the sky, not whatever is behind the block. Blocks that are normally see-through
     * (leaves, vines, grass, glass) skip the first part, so you see through their clear pixels.
     */
    @Override
    public void emitQuads(QuadEmitter emitter, BlockAndTintGetter view, BlockPos pos, BlockState state, RandomSource random,
                          Predicate<Direction> cullTest) {
        if (!PaintFlag.painted(block)) {
            // clear block: whatever layer it normally uses, draw it in "solid"
            emitter.pushTransform(layer(ChunkSectionLayer.SOLID));
            wrapped.emitQuads(emitter, view, pos, state, random, cullTest);
            emitter.popTransform();
            return;
        }
        List<BlockStateModelPart> list = new ArrayList<>();
        wrapped.collectParts(random, list);
        boolean seeThrough = SeeThrough.is(state, list);
        for (BlockStateModelPart original : list) {
            if (!seeThrough) { // leaves, glass etc: clear pixels stay see-through
                emitter.pushTransform(layer(ChunkSectionLayer.SOLID));
                original.emitQuads(emitter, cullTest);
                emitter.popTransform();
            }
            parts.computeIfAbsent(original, Part::new).emitQuads(emitter, cullTest);
        }
    }

    /** Puts every quad in the given layer, keeping the rest of its settings. */
    private static QuadTransform layer(ChunkSectionLayer layer) {
        return q -> {
            q.chunkLayer(layer);
            return true;
        };
    }

    @Override
    public Material.Baked particleMaterial() {
        return new Material.Baked(paint, false);
    }

    @Override
    public int materialFlags() {
        return wrapped.materialFlags();
    }

    private final class Part implements BlockStateModelPart {
        private final BlockStateModelPart original;
        private final List<BakedQuad> general;
        private final Map<Direction, List<BakedQuad>> sided = new EnumMap<>(Direction.class);

        Part(BlockStateModelPart original) {
            this.original = original;
            this.general = Retexture.quads(original.getQuads(null), paint, faces, PaintedBlockModel.this::faceOf);
            for (Direction d : Direction.values())
                sided.put(d, Retexture.quads(original.getQuads(d), paint, faces, PaintedBlockModel.this::faceOf));
        }

        @Override
        public List<BakedQuad> getQuads(@Nullable Direction side) {
            return side == null ? general : sided.get(side);
        }

        @Override
        public boolean useAmbientOcclusion() {
            return original.useAmbientOcclusion();
        }

        @Override
        public Material.Baked particleMaterial() {
            return new Material.Baked(paint, false);
        }

        @Override
        public int materialFlags() {
            return original.materialFlags();
        }
    }
}
