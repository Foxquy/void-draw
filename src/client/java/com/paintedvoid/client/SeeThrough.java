package com.paintedvoid.client;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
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

    /** While set, RenderLayersMixin hands back Minecraft's own layer for a block. */
    public static final ThreadLocal<Boolean> VANILLA = ThreadLocal.withInitial(() -> false);
    private static final Map<Block, Boolean> CACHE = new ConcurrentHashMap<>();

    public static boolean is(BlockState state) {
        return CACHE.computeIfAbsent(state.getBlock(), b -> {
            if (b instanceof LeavesBlock) return true; // solid with "fast" graphics, but still leaves
            VANILLA.set(true);
            try {
                return ItemBlockRenderTypes.getChunkRenderType(state) != ChunkSectionLayer.SOLID;
            } finally {
                VANILLA.set(false);
            }
        });
    }
}
