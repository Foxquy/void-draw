package com.paintedvoid.client.mixin;

import com.paintedvoid.PaintKeys;
import com.paintedvoid.client.ClientPaints;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The game draws each inventory icon once and reuses the picture while the item's "identity" stays the same.
 * Adding the painting to the identity makes it draw the icon again as soon as the item is painted.
 */
@Mixin(ItemModelResolver.class)
public class ItemModelResolverMixin {
    @Inject(method = "appendItemLayers", at = @At("HEAD"))
    private void paintedvoid$paintingIsPartOfIcon(ItemStackRenderState state, ItemStack stack, ItemDisplayContext ctx,
                                                  Level level, ItemOwner owner, int seed, CallbackInfo ci) {
        Identifier key = PaintKeys.of(stack.getItem());
        int[] painting = key == null ? null : ClientPaints.get(key);
        if (painting != null) state.appendModelIdentityElement(painting);
    }
}
