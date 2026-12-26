package com.paintedvoid.client;

import com.paintedvoid.PaintKeys;
import com.paintedvoid.net.Payloads;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderHandlerRegistry;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.Material;

public class PaintedVoidClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        SkyBlocks.init();

        ModelLoadingPlugin.register(ctx -> ctx.modifyBlockModelAfterBake().register((model, c) -> {
            var key = PaintKeys.of(c.state().getBlock());
            TextureAtlasSprite paint = c.baker().sprites().get(
				new Material(TextureAtlas.LOCATION_BLOCKS, PaintKeys.spriteId(key)), () -> "paintedvoid");
            return new PaintedBlockModel(model, c.state().getBlock(), paint);
        }));

        FluidRenderHandlerRegistry.INSTANCE.register(Fluids.WATER, Fluids.FLOWING_WATER,
                new PaintedFluidHandler(PaintKeys.of(Blocks.WATER)));
        FluidRenderHandlerRegistry.INSTANCE.register(Fluids.LAVA, Fluids.FLOWING_LAVA,
                new PaintedFluidHandler(PaintKeys.of(Blocks.LAVA)));

        ClientPlayNetworking.registerGlobalReceiver(Payloads.SyncPaint.ID,
                (p, ctx) -> ClientPaints.accept(p.key(), p.pixels(), p.painter()));
        ClientPlayNetworking.registerGlobalReceiver(Payloads.OpenPainter.ID,
                (p, ctx) -> ctx.client().setScreen(new PaintScreen(p.key())));

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(ClientPaints::clear));
        ClientTickEvents.END_CLIENT_TICK.register(ClientPaints::tick);
    }
}
