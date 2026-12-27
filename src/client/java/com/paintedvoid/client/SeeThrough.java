package com.paintedvoid.client;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Blocks that are normally see-through in places: leaves, vines, grass, flowers, glass, ice...
 * When painted, the pixels you leave clear stay see-through, so you can see the blocks behind.
 * (On a normal solid block, like stone or a log, clear pixels show the sky instead.)
 */
public final class SeeThrough {
    private SeeThrough() {}

    private static final Map<Block, Boolean> CACHE = new ConcurrentHashMap<>();

    /** @param parts the block's own, unpainted model parts */
    public static boolean is(BlockState state, List<BlockStateModelPart> parts) {
        return CACHE.computeIfAbsent(state.getBlock(), b -> {
            if (b instanceof LeavesBlock) return true; // solid with "fast" graphics, but still leaves
            for (BlockStateModelPart part : parts) {
                if (hasHoles(part.getQuads(null))) return true;
                for (Direction d : Direction.values()) if (hasHoles(part.getQuads(d))) return true;
            }
            return false;
        });
    }

    private static boolean hasHoles(List<BakedQuad> quads) {
        for (BakedQuad q : quads) if (q.materialInfo().layer() != ChunkSectionLayer.SOLID) return true;
        return false;
    }
}
