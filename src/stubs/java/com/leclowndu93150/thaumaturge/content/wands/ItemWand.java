package com.leclowndu93150.thaumaturge.content.wands;
import com.leclowndu93150.thaumaturge.api.wands.WandCap;
import com.leclowndu93150.thaumaturge.api.wands.WandRod;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
public class ItemWand extends Item {
    public ItemWand(Item.Properties props) { super(props); }
    public static ItemStack create(Item wandItem, WandCap cap, WandRod rod, boolean sceptre) { throw new AssertionError(); }
}
