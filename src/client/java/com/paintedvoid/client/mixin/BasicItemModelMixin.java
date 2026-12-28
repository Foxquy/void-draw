package com.paintedvoid.client.mixin;

import com.paintedvoid.client.PaintedItems;
import java.util.List;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.CuboidItemModelWrapper;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.ItemQuads;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Items: invisible until painted, then drawn with the painting. */
@Mixin(CuboidItemModelWrapper.class)
public class BasicItemModelMixin {
    @Redirect(method = "update", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/item/ItemStackRenderState$LayerRenderState;setQuads(Lnet/minecraft/client/resources/model/geometry/ItemQuads;)V"))
    private void paintedvoid$paintQuads(ItemStackRenderState.LayerRenderState layer, ItemQuads original,
                                        ItemStackRenderState state, ItemStack stack, ItemModelResolver resolver,
                                        ItemDisplayContext ctx, ClientLevel world, ItemOwner owner, int seed) {
        List<BakedQuad> painted = PaintedItems.quadsFor(stack.getItem(), original.all());
        if (painted == null) layer.setQuads(ItemQuads.EMPTY);
        else layer.setQuads(painted == original.all() ? original : ItemQuads.split(painted));
    }
}
