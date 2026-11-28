package com.kazakhpox.classicgauntlet.mixin;

import com.kazakhpox.classicgauntlet.client.wrench.GauntletWrench;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Hooks Caster's Gauntlet's item renderer to draw the wrench focus on the back of the hand. */
@Mixin(targets = "com.bocha.castersgauntlet.client.PulsingFocusRenderer", remap = false)
public abstract class PulsingFocusRendererMixin {
    @Inject(method = "renderByItem", at = @At("TAIL"))
    private void classicGauntlet$wrench(ItemStack stack, ItemDisplayContext ctx, PoseStack pose,
            MultiBufferSource buffers, int light, int overlay, CallbackInfo ci) {
        GauntletWrench.render(stack, ctx, pose, buffers, light, overlay);
    }
}
