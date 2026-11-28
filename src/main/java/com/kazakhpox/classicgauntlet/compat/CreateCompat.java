package com.kazakhpox.classicgauntlet.compat;

import com.kazakhpox.classicgauntlet.GauntletCharge;
import com.kazakhpox.classicgauntlet.PowerSource;
import com.simibubi.create.content.equipment.armor.BacktankUtil;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Tops the pneumatic gauntlet's small air reservoir up from worn backtanks, like the Extendo Grip. */
public final class CreateCompat {
    private CreateCompat() {}

    public static void refill(ItemStack wand, Player player) {
        if (player.tickCount % 10 != 0) {
            return;
        }
        PowerSource source = PowerSource.PNEUMATIC;
        int need = source.bufferSize() - GauntletCharge.get(wand);
        if (need <= 0) {
            return;
        }
        for (ItemStack tank : BacktankUtil.getAllWithAir(player)) {
            int take = Math.min(need, BacktankUtil.getAir(tank));
            if (take <= 0) {
                continue;
            }
            BacktankUtil.consumeAir(player, tank, take);
            need -= GauntletCharge.fill(wand, source, take);
            if (need <= 0) {
                return;
            }
        }
    }
}
