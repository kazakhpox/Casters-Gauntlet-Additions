package com.kazakhpox.classicgauntlet;

import com.leclowndu93150.thaumaturge.api.wands.WandRod;
import com.leclowndu93150.thaumaturge.content.wands.WandVisHelper;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** Helpers for the resource buffer kept on powered gauntlets. */
public final class GauntletCharge {
    private GauntletCharge() {}

    public static int get(ItemStack stack) {
        return stack.getOrDefault(ClassicGauntlet.CHARGE.get(), 0);
    }

    public static void set(ItemStack stack, int value) {
        stack.set(ClassicGauntlet.CHARGE.get(), Math.max(0, value));
    }

    /** Adds up to {@code amount} units, returns how much was accepted. */
    public static int fill(ItemStack stack, PowerSource source, int amount) {
        int charge = get(stack);
        int accepted = Math.max(0, Math.min(amount, source.bufferSize() - charge));
        if (accepted > 0) {
            set(stack, charge + accepted);
        }
        return accepted;
    }

    /** The power source of the gauntlet's inlay, or null for ordinary inlays and non-gauntlets. */
    public static @Nullable PowerSource sourceOf(ItemStack stack) {
        if (stack.isEmpty() || stack.getItem() != ClassicGauntlet.gauntletItem()) {
            return null;
        }
        WandRod rod;
        try {
            rod = WandVisHelper.getParts(stack).rod();
        } catch (RuntimeException e) {
            return null;
        }
        for (PowerSource source : PowerSource.values()) {
            if (ClassicGauntlet.RODS_BY_SOURCE.get(source).get() == rod) {
                return source;
            }
        }
        return null;
    }
}
