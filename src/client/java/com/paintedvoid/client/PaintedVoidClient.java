package com.paintedvoid.client;

import com.paintedvoid.PaintKeys;
import com.paintedvoid.net.Payloads;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderingRegistry;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.sprite.Material;

public class PaintedVoidClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ModelLoadingPlugin.register(ctx -> ctx.modifyBlockModelAfterBake().register((model, c) -> {
            var key = PaintKeys.of(c.state().getBlock());
            TextureAtlasSprite paint = c.baker().materials()
                    .get(new Material(PaintKeys.spriteId(key)), () -> "paintedvoid").sprite();
            return new PaintedBlockModel(model, c.state().getBlock(), paint);
        }));

        paintedFluid(PaintKeys.of(Blocks.WATER), Fluids.WATER);
        paintedFluid(PaintKeys.of(Blocks.LAVA), Fluids.LAVA);

        ClientPlayNetworking.registerGlobalReceiver(Payloads.SyncPaint.ID,
                (p, ctx) -> ClientPaints.accept(p.key(), p.pixels(), p.painter()));
        ClientPlayNetworking.registerGlobalReceiver(Payloads.OpenPainter.ID,
                (p, ctx) -> ctx.client().gui.setScreen(new PaintScreen(p.key())));

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(ClientPaints::clear));
        ClientTickEvents.END_CLIENT_TICK.register(ClientPaints::tick);
    }

    /** Painted water/lava use the painting for the still, flowing and overlay textures. */
    private static void paintedFluid(Identifier key, Fluid fluid) {
        Material paint = new Material(PaintKeys.spriteId(key), true);
        FluidModel.Unbaked model = new FluidModel.Unbaked(paint, paint, paint, null);
        FluidRenderingRegistry.register(fluid, model);
    }
}
