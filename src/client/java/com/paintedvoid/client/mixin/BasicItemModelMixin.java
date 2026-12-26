package com.paintedvoid.client.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.paintedvoid.client.PaintedItems;
import java.util.Collection;
import java.util.List;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.item.BlockModelWrapper;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Items: invisible until painted, then drawn with the painting. */
@Mixin(BlockModelWrapper.class)
public class BasicItemModelMixin {
    @Shadow @Final private List<BakedQuad> quads;

    @SuppressWarnings("unchecked")
    @Redirect(method = "update", at = @At(value = "INVOKE", target = "Ljava/util/List;addAll(Ljava/util/Collection;)Z"))
    private boolean paintedvoid$paintQuads(List<BakedQuad> target, Collection<? extends BakedQuad> original,
                                           ItemStackRenderState state, ItemStack stack, ItemModelResolver resolver,
                                           ItemDisplayContext ctx, ClientLevel world, ItemOwner owner, int seed) {
        List<BakedQuad> painted = PaintedItems.quadsFor(stack.getItem(), (List<BakedQuad>) original);
        return painted != null && target.addAll(painted);
    }

    /** Paintings live in the block atlas, so painted items must be drawn from it, not the item atlas. */
    @Inject(method = "update", at = @At("RETURN"))
    private void paintedvoid$useBlockAtlas(ItemStackRenderState state, ItemStack stack, ItemModelResolver resolver,
                                           ItemDisplayContext ctx, ClientLevel world, ItemOwner owner, int seed,
                                           CallbackInfo ci, @Local ItemStackRenderState.LayerRenderState layer) {
        List<BakedQuad> painted = PaintedItems.quadsFor(stack.getItem(), quads);
        if (painted != null && painted != quads) layer.setRenderType(Sheets.translucentBlockItemSheet());
    }
}
