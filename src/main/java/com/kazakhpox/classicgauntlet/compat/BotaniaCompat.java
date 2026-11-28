package com.kazakhpox.classicgauntlet.compat;

import com.kazakhpox.classicgauntlet.GauntletCharge;
import com.kazakhpox.classicgauntlet.PowerSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.capabilities.ItemCapability;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import velrondevs.botania.api.mana.ManaItem;
import velrondevs.botania.api.mana.ManaItemHandler;

/**
 * Botania integration: the mana gauntlet exposes its buffer as a {@link ManaItem} so a mana pool
 * charges it, and it draws from mana tablets / mana rings when the buffer runs low.
 */
public final class BotaniaCompat {
    private static final ResourceLocation MANA_ITEM_ID = ResourceLocation.fromNamespaceAndPath("botania", "mana_item");

    private BotaniaCompat() {}

    public static void registerCapability(RegisterCapabilitiesEvent event, Item gauntlet) {
        ItemCapability<ManaItem, Void> cap = ItemCapability.createVoid(MANA_ITEM_ID, ManaItem.class);
        event.registerItem(
                cap,
                (stack, ctx) -> GauntletCharge.sourceOf(stack) == PowerSource.MANA ? new GauntletManaItem(stack) : null,
                gauntlet);
    }

    public static void refill(ItemStack wand, Player player) {
        if (player.tickCount % 10 != 0) {
            return;
        }
        int need = PowerSource.MANA.bufferSize() - GauntletCharge.get(wand);
        if (need <= 0) {
            return;
        }
        try {
            int got = ManaItemHandler.instance().requestMana(wand, player, need, true);
            GauntletCharge.fill(wand, PowerSource.MANA, got);
        } catch (LinkageError ignored) {
            // Botania API mismatch: the gauntlet still works from its own buffer.
        }
    }

    /** Implements both the 1.20 and 1.21 ManaItem method names; unknown ones are simply unused. */
    private record GauntletManaItem(ItemStack stack) implements ManaItem {
        @Override public int getMana() { return GauntletCharge.get(stack); }
        @Override public int getMaxMana() { return PowerSource.MANA.bufferSize(); }
        @Override public void addMana(int mana) {
            GauntletCharge.set(stack, Math.min(getMaxMana(), getMana() + mana));
        }
        @Override public boolean canReceiveManaFromPool(BlockEntity pool) { return true; }
        @Override public boolean isNoExport() { return true; }
        // Only pools charge the gauntlet; it never feeds or receives from other items.
        @Override public boolean canReceiveManaFromItem(ItemStack other) { return false; }
        @Override public boolean canExportManaToPool(BlockEntity pool) { return false; }
        @Override public boolean canExportManaToItem(ItemStack other) { return false; }
        @Override public boolean acceptDispatchedManaFromItem(ItemStack other) { return false; }
        @Override public boolean refuseRequestedManaFromItem(ItemStack other) { return true; }
        @Override public boolean canDrainManaToPool(BlockEntity pool) { return false; }
        @Override public boolean canSendRequestedManaToItem(ItemStack other) { return false; }
    }
}
