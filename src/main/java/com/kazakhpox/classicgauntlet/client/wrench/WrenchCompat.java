package com.kazakhpox.classicgauntlet.client.wrench;

import com.leclowndu93150.thaumaturge.api.spell.Spell;
import com.leclowndu93150.thaumaturge.api.spell.Spells;
import dev.createthaumaturgy.compat.ThaumaturgeInternals;
import dev.createthaumaturgy.spell.WrenchEffect;
import dev.createthaumaturgy.spell.WrenchSnap;
import java.util.function.IntConsumer;
import net.minecraft.world.item.ItemStack;

/** Everything that touches Create Thaumaturgy classes. Only loaded when that mod is present. */
final class WrenchCompat {
    private WrenchCompat() {}

    static boolean hasWrench(ItemStack gauntlet) {
        ItemStack focus = ThaumaturgeInternals.socketedFocus(gauntlet);
        if (focus == null || focus.isEmpty()) {
            return false;
        }
        Spell spell = Spells.spellOf(focus);
        return spell != null && WrenchEffect.in(spell);
    }

    /** Chains onto Create Thaumaturgy's snap callback so the gauntlet plays its own snap. */
    static void hookSnap(IntConsumer ours) {
        IntConsumer previous = WrenchSnap.onClient;
        WrenchSnap.onClient = id -> {
            if (previous != null) {
                previous.accept(id);
            }
            ours.accept(id);
        };
    }
}
