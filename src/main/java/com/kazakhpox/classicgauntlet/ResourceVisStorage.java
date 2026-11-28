package com.kazakhpox.classicgauntlet;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.aspect.TTAspects;
import com.leclowndu93150.thaumaturge.api.wands.IWandVisStorage;
import com.leclowndu93150.thaumaturge.api.wands.WandVis;
import com.leclowndu93150.thaumaturge.content.wands.WandVisHelper;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;

/**
 * Vis storage backed by a single resource buffer. Every primal pool shows the vis the buffer can
 * pay for; spending vis of any aspect drains the buffer. Vis offered to the gauntlet (node or aura
 * charging) is refused: these gauntlets are recharged by their own resource only.
 */
public final class ResourceVisStorage implements IWandVisStorage {
    private static final int CENTIVIS_PER_VIS = 100;

    private final PowerSource source;

    public ResourceVisStorage(PowerSource source) {
        this.source = source;
    }

    @Override
    public WandVis getVis(ItemStack wand) {
        long charge = GauntletCharge.get(wand);
        if (charge <= 0) {
            return WandVis.EMPTY;
        }
        int max = WandVisHelper.getMaxVis(wand);
        int perPool = (int) Math.min(max, charge * CENTIVIS_PER_VIS / source.unitsPerVis);
        if (perPool <= 0) {
            return WandVis.EMPTY;
        }
        Map<ResourceKey<IAspect>, Integer> map = new LinkedHashMap<>();
        for (ResourceKey<IAspect> primal : TTAspects.PRIMALS) {
            map.put(primal, perPool);
        }
        return new WandVis(map);
    }

    @Override
    public void setVis(ItemStack wand, WandVis vis) {
        WandVis old = getVis(wand);
        int max = WandVisHelper.getMaxVis(wand);
        long spentCentivis = 0;
        boolean allFull = true;
        for (ResourceKey<IAspect> primal : TTAspects.PRIMALS) {
            int before = old.amount(primal);
            int after = vis.amount(primal);
            if (after < before) {
                spentCentivis += before - after;
            }
            if (after < max) {
                allFull = false;
            }
        }
        if (allFull) {
            // Creative "fill" (or anything topping every pool): treat as a full recharge.
            GauntletCharge.set(wand, source.bufferSize());
            return;
        }
        if (spentCentivis > 0) {
            long cost = (spentCentivis * source.unitsPerVis + CENTIVIS_PER_VIS - 1) / CENTIVIS_PER_VIS;
            GauntletCharge.set(wand, (int) Math.max(0, GauntletCharge.get(wand) - cost));
        }
    }
}
