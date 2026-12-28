package com.paintedvoid.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.paintedvoid.PaintKeys;
import com.paintedvoid.client.ClientPaints;
import com.paintedvoid.client.ShapeTextures;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.entity.layers.EquipmentLayerRenderer;
import net.minecraft.client.resources.model.EquipmentClientInfo;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.EquipmentAsset;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Worn armour is invisible until someone paints it, then it's drawn with the painting. */
@Mixin(EquipmentLayerRenderer.class)
public class EquipmentRendererMixin {
    /** Set at the start of each render call (render thread only): is this painted body armour? */
    private boolean paintedvoid$painted;

   
    private static final String RENDER = "renderLayers(Lnet/minecraft/client/resources/model/EquipmentClientInfo$LayerType;Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lnet/minecraft/world/item/ItemStack;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/resources/Identifier;II)I";


    private static Identifier paintedvoid$key(EquipmentClientInfo.LayerType type, ResourceKey<EquipmentAsset> asset) {
        if (type != EquipmentClientInfo.LayerType.HUMANOID && type != EquipmentClientInfo.LayerType.HUMANOID_LEGGINGS) return null;
        return PaintKeys.armor(asset);
    }

    
        @Inject(method = RENDER, at = @At("HEAD"), cancellable = true)
    private void paintedvoid$hide(
            EquipmentClientInfo.LayerType type,
            ResourceKey<EquipmentAsset> asset,
            Model<?> model,
            Object renderState,
            ItemStack stack,
            PoseStack matrices,
            SubmitNodeCollector collector,
            int light,
            @Nullable Identifier texture,
            int outline,
            int order,
            CallbackInfoReturnable<Integer> ci
    ) {
        Identifier key = paintedvoid$key(type, asset);
        paintedvoid$painted = key != null;

        if (key != null && ClientPaints.get(key) == null) {
            ci.setReturnValue(order);
        }
    }


    @Redirect(method = RENDER, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/rendertype/RenderTypes;armorCutoutNoCull(Lnet/minecraft/resources/Identifier;)Lnet/minecraft/client/renderer/rendertype/RenderType;"))
    private RenderType paintedvoid$texture(Identifier tex, EquipmentClientInfo.LayerType type, ResourceKey<EquipmentAsset> asset) {
        return RenderTypes.armorCutoutNoCull(paintedvoid$painting(tex, type, asset));
    }

    /** Enchanted armour uses a second draw call with the shimmer built in. */
    @Redirect(method = RENDER, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/rendertype/RenderTypes;armorCutoutNoCullGlint(Lnet/minecraft/resources/Identifier;)Lnet/minecraft/client/renderer/rendertype/RenderType;"))
    private RenderType paintedvoid$glintTexture(Identifier tex, EquipmentClientInfo.LayerType type, ResourceKey<EquipmentAsset> asset) {
        return RenderTypes.armorCutoutNoCullGlint(paintedvoid$painting(tex, type, asset));
    }

    private Identifier paintedvoid$painting(Identifier tex, EquipmentClientInfo.LayerType type, ResourceKey<EquipmentAsset> asset) {
        Identifier key = paintedvoid$key(type, asset);
        Identifier painted = key == null ? null : ShapeTextures.armor(key, type == EquipmentClientInfo.LayerType.HUMANOID_LEGGINGS);
        return painted == null ? tex : painted;
    }

    /** Painted armour shows the painted colours, not tinted by leather dye. */
    @ModifyArg(method = RENDER, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/OrderedSubmitNodeCollector;submitModel(Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/rendertype/RenderType;IIILnet/minecraft/client/renderer/texture/UvMapping;I)V"),
            index = 6)
    private int paintedvoid$noTint(int color) {
        return paintedvoid$painted ? -1 : color;
    }
}
