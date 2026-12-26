package com.paintedvoid.client.mixin;

import com.paintedvoid.client.PaintedItems;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.Collection;
import java.util.List;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.item.BlockModelWrapper;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Items: invisible until painted, then drawn with the painting. */
@Mixin(BlockModelWrapper.class)
public class BasicItemModelMixin {
    @SuppressWarnings("unchecked")
    @Redirect(method = "update", at = @At(value = "INVOKE", target = "Ljava/util/List;addAll(Ljava/util/Collection;)Z"))
    private boolean paintedvoid$paintQuads(List<BakedQuad> target, Collection<? extends BakedQuad> quads,
                                           ItemStackRenderState state, ItemStack stack, ItemModelResolver resolver,
                                           ItemDisplayContext ctx, ClientLevel world, LivingEntity user, int seed) {
        List<BakedQuad> painted = PaintedItems.quadsFor(stack.getItem(), (List<BakedQuad>) quads);
        return painted != null && target.addAll(painted);
    }
}
